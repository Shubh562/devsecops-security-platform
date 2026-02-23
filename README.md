# DevSecOps Security Scanning Platform (Bank Security Gate)

Production-grade DevSecOps scanning platform for regulated financial institutions.  
This system provides a 3-tier security gate that blocks deployment when policy violations are detected.

## Architecture (ASCII)

```
┌──────────────────────────┐
│         Frontend         │
│  React Dashboard (UI)    │
└──────────────┬───────────┘
               │
               ▼
┌──────────────────────────┐
│       Backend API        │
│ Spring Boot 3, Java 17   │
│ Scan orchestration       │
└──────────────┬───────────┘
               │
               ▼
┌──────────────────────────┐
│    Scanner Engine        │
│ gitleaks/semgrep/trivy   │
│ CLI tooling + JSON parse │
└──────────────────────────┘
```

## Why This Matters for Banks

- Automated compliance reduces audit overhead and enforces secure SDLC.
- Supply chain risk is controlled via SCA and vulnerability gating.
- Secrets exposure is blocked before deployment.
- Security-in-the-flow ensures policy enforcement without manual approvals.
- Aligns with SOC2, PCI-DSS, ISO 27001, and internal risk controls.

## Key Capabilities

- Upload ZIP or scan Git repo URL
- Real security scanning (GitLeaks, Semgrep, Trivy)
- Unified vulnerability model
- Security gate blocking (HIGH/CRITICAL or secrets)
- Dashboard with counts, history, and JSON report download
- CI/CD pipeline gate integration

## Project Structure

```
devsecops-security-platform/
├── backend/
├── frontend/
├── scanner-engine/
├── demo/
│   ├── vulnerable-sample.zip
│   └── fixed-sample.zip
├── docker-compose.yml
└── .github/workflows/secure-ci.yml
```

## How to Run Locally

```bash
cd devsecops-security-platform
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8081
- Scanner: http://localhost:9000/health

## Demo Steps

1) Upload `demo/vulnerable-sample.zip`
   - Expected: secret detected, SAST SQL injection, vulnerable dependency
   - Gate: **FAILED**

2) Upload `demo/fixed-sample.zip`
   - Expected: no high findings
   - Gate: **PASSED**

## API Endpoints

- `POST /api/scan/upload` (multipart ZIP)
- `POST /api/scan/repo` (JSON `{ "repoUrl": "..." }`)
- `GET /api/scan/{id}/status`
- `GET /api/scan/{id}/results`
- `GET /api/scan/{id}/download`

## Security Gate Logic

Blocked when:
- Any **HIGH** or **CRITICAL** vulnerability exists
- Any **SECRET** detected

Banner:
- 🔴 SECURITY GATE FAILED – DEPLOYMENT BLOCKED
- 🟢 SECURITY GATE PASSED – READY FOR DEPLOYMENT

## Tools Used

- **GitLeaks**: secret scanning
- **Semgrep**: SAST for Java
- **Trivy (fs/image)**: SCA and container scanning

## CI/CD Integration

GitHub Actions workflow in `.github/workflows/secure-ci.yml`:
- Build backend
- Run secret scan, SAST, SCA
- Block deployment on failures

## Screenshots (Placeholders)

- `docs/screenshots/upload-page.png`
- `docs/screenshots/dashboard.png`
- `docs/screenshots/gate-failed.png`
- `docs/screenshots/gate-passed.png`

## Resume Bullet Points

- Built a 3-tier DevSecOps scanning platform with enforceable security gates for regulated banking environments.
- Automated compliance enforcement with real secret, SAST, SCA, and container scanning integrations.
- Implemented policy-driven deployment blocking and security posture dashboards for enterprise leadership.
- Delivered a fully containerized platform ready for CI/CD integration.
