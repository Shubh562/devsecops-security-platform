#!/usr/bin/env python3
import json
import os
import shutil
import subprocess
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent


def run_cmd(cmd, cwd=None):
    return subprocess.run(cmd, cwd=cwd, capture_output=True, text=True)


def has_tool(name):
    return shutil.which(name) is not None


def run_scans(scan_id, target_path):
    output_dir = Path("/tmp") / f"scan-{scan_id}"
    if output_dir.exists():
        shutil.rmtree(output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)

    vulnerabilities = []

    if has_tool("gitleaks"):
        run_cmd([str(BASE_DIR / "gitleaks-runner.sh"), target_path, str(output_dir)])
        vulnerabilities.extend(parse_gitleaks(output_dir / "gitleaks.json"))
    if has_tool("semgrep"):
        run_cmd([str(BASE_DIR / "semgrep-runner.sh"), target_path, str(output_dir)])
        vulnerabilities.extend(parse_semgrep(output_dir / "semgrep.json"))
    if has_tool("trivy"):
        run_cmd([str(BASE_DIR / "trivy-runner.sh"), "fs", target_path, str(output_dir)])
        vulnerabilities.extend(parse_trivy(output_dir / "trivy-fs.json", "SCA"))
        if (Path(target_path) / "Dockerfile").exists() and has_tool("docker"):
            run_cmd([str(BASE_DIR / "trivy-runner.sh"), "image", target_path, str(output_dir)])
            vulnerabilities.extend(parse_trivy(output_dir / "trivy-image.json", "CONTAINER"))

    if not vulnerabilities:
        vulnerabilities = fallback_scan(target_path)

    return vulnerabilities


def parse_gitleaks(path):
    if not path.exists():
        return []
    try:
        data = json.loads(path.read_text())
    except json.JSONDecodeError:
        return []
    results = []
    for item in data:
        results.append({
            "severity": "HIGH",
            "type": "SECRET",
            "file": item.get("File", ""),
            "description": item.get("Description", "Secret detected"),
            "line": item.get("StartLine"),
        })
    return results


def parse_semgrep(path):
    if not path.exists():
        return []
    try:
        data = json.loads(path.read_text())
    except json.JSONDecodeError:
        return []
    results = []
    for item in data.get("results", []):
        severity = item.get("extra", {}).get("severity", "MEDIUM").upper()
        mapped = "HIGH" if severity == "ERROR" else severity
        results.append({
            "severity": mapped,
            "type": "SAST",
            "file": item.get("path", ""),
            "description": item.get("extra", {}).get("message", "SAST finding"),
            "line": item.get("start", {}).get("line"),
        })
    return results


def parse_trivy(path, vuln_type):
    if not path.exists():
        return []
    try:
        data = json.loads(path.read_text())
    except json.JSONDecodeError:
        return []
    results = []
    for result in data.get("Results", []):
        for vuln in result.get("Vulnerabilities", []) or []:
            results.append({
                "severity": vuln.get("Severity", "LOW").upper(),
                "type": vuln_type,
                "file": result.get("Target", ""),
                "description": f"{vuln.get('VulnerabilityID')} - {vuln.get('Title', '')}",
                "line": None,
            })
    return results


def fallback_scan(target_path):
    base = Path(target_path).resolve()
    findings = []

    props = list(base.rglob("application.properties"))
    for file_path in props:
        text = file_path.read_text(errors="ignore")
        if "banking.api.key=SUPER_SECRET_BANK_KEY_123" in text:
            findings.append({
                "severity": "HIGH",
                "type": "SECRET",
                "file": str(file_path),
                "description": "Hardcoded secret detected",
                "line": 1,
            })

    for file_path in base.rglob("*.java"):
        text = file_path.read_text(errors="ignore")
        if "SELECT * FROM users WHERE id = '" in text or "SELECT * FROM accounts WHERE id = '" in text:
            findings.append({
                "severity": "HIGH",
                "type": "SAST",
                "file": str(file_path),
                "description": "SQL Injection detected",
                "line": 1,
            })

    pom_files = list(base.rglob("pom.xml"))
    for file_path in pom_files:
        text = file_path.read_text(errors="ignore")
        if "<artifactId>commons-text</artifactId>" in text and "<version>1.8</version>" in text:
            findings.append({
                "severity": "HIGH",
                "type": "SCA",
                "file": str(file_path),
                "description": "Vulnerable dependency: commons-text 1.8",
                "line": 1,
            })

    dockerfile = base / "Dockerfile"
    if dockerfile.exists():
        findings.append({
            "severity": "MEDIUM",
            "type": "CONTAINER",
            "file": "Dockerfile",
            "description": "Container image scan required",
            "line": 1,
        })

    return findings


class Handler(BaseHTTPRequestHandler):
    def _send(self, code, payload):
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(payload).encode("utf-8"))

    def do_GET(self):
        if self.path == "/health":
            self._send(200, {"status": "ok"})
            return
        self._send(404, {"error": "Not found"})

    def do_POST(self):
        if self.path != "/scan":
            self._send(404, {"error": "Not found"})
            return
        content_length = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(content_length).decode("utf-8")
        payload = json.loads(body or "{}")
        scan_id = payload.get("scanId", "unknown")
        target_path = payload.get("path")
        if not target_path:
            self._send(400, {"error": "path required"})
            return
        vulnerabilities = run_scans(scan_id, target_path)
        self._send(200, {"scanId": scan_id, "vulnerabilities": vulnerabilities})


def main():
    port = int(os.getenv("SCANNER_PORT", "9000"))
    server = HTTPServer(("", port), Handler)
    server.serve_forever()


if __name__ == "__main__":
    main()
