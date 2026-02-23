import { useEffect, useState } from "react";

const API_BASE = import.meta.env.VITE_API_BASE || "http://localhost:8081";

const severityColors = {
  CRITICAL: "var(--red)",
  HIGH: "var(--red)",
  MEDIUM: "var(--orange)",
  LOW: "var(--yellow)",
};

export default function App() {
  const [file, setFile] = useState(null);
  const [repoUrl, setRepoUrl] = useState("");
  const [activeScan, setActiveScan] = useState(null);
  const [results, setResults] = useState(null);
  const [scanHistory, setScanHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    fetchHistory();
  }, []);

  const fetchHistory = async () => {
    try {
      const response = await fetch(`${API_BASE}/api/scan`);
      const data = await response.json();
      setScanHistory(data);
    } catch (err) {
      setError("Unable to fetch scan history.");
    }
  };

  const startUploadScan = async () => {
    if (!file) {
      setError("Please upload a ZIP file.");
      return;
    }
    setError("");
    setLoading(true);
    const form = new FormData();
    form.append("file", file);
    const response = await fetch(`${API_BASE}/api/scan/upload`, {
      method: "POST",
      body: form,
    });
    const data = await response.json();
    setActiveScan(data);
    pollStatus(data.id);
  };

  const startRepoScan = async () => {
    if (!repoUrl) {
      setError("Please enter a repository URL.");
      return;
    }
    setError("");
    setLoading(true);
    const response = await fetch(`${API_BASE}/api/scan/repo`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ repoUrl }),
    });
    const data = await response.json();
    setActiveScan(data);
    pollStatus(data.id);
  };

  const pollStatus = async (id) => {
    let status = "QUEUED";
    while (status === "QUEUED" || status === "RUNNING") {
      await new Promise((resolve) => setTimeout(resolve, 2000));
      const response = await fetch(`${API_BASE}/api/scan/${id}/status`);
      const data = await response.json();
      status = data.status;
      setActiveScan(data);
    }
    const resultsResponse = await fetch(`${API_BASE}/api/scan/${id}/results`);
    const data = await resultsResponse.json();
    setResults(data);
    setLoading(false);
    fetchHistory();
  };

  const gateBanner = () => {
    if (!results) return null;
    const blocked = results.securityGate === "BLOCKED";
    return (
      <div className={`banner ${blocked ? "fail" : "pass"}`}>
        {blocked
          ? "🔴 SECURITY GATE FAILED – DEPLOYMENT BLOCKED"
          : "🟢 SECURITY GATE PASSED – READY FOR DEPLOYMENT"}
      </div>
    );
  };

  return (
    <div className="app">
      <header className="hero">
        <div>
          <p className="eyebrow">Bank Security Gate Platform</p>
          <h1>DevSecOps Security Scanning Platform</h1>
          <p>
            Upload code or scan a repository to enforce enterprise-grade security
            gates for regulated banking environments.
          </p>
        </div>
        <div className="hero-card">
          <h3>Gate Policy</h3>
          <ul>
            <li>Block on HIGH/CRITICAL vulnerabilities</li>
            <li>Block on any secret detection</li>
            <li>Approve only when all gates pass</li>
          </ul>
        </div>
      </header>

      <main className="content">
        <section className="panel">
          <h2>Start a Scan</h2>
          <div className="scan-grid">
            <div className="card">
              <h3>Upload Source Code</h3>
              <input
                type="file"
                accept=".zip"
                onChange={(event) => setFile(event.target.files[0])}
              />
              <button className="primary" onClick={startUploadScan}>
                Start Scan
              </button>
            </div>
            <div className="card">
              <h3>Repository URL</h3>
              <input
                type="text"
                placeholder="https://github.com/org/repo.git"
                value={repoUrl}
                onChange={(event) => setRepoUrl(event.target.value)}
              />
              <button className="primary" onClick={startRepoScan}>
                Start Scan
              </button>
            </div>
            <div className="card">
              <h3>Scan Status</h3>
              <p>Status: {activeScan?.status || "IDLE"}</p>
              <p>Security Gate: {activeScan?.securityGate || "PENDING"}</p>
              {loading && <div className="spinner">Scanning...</div>}
            </div>
          </div>
          {error && <p className="error">{error}</p>}
        </section>

        {gateBanner()}

        {results && (
          <section className="panel">
            <div className="panel-header">
              <h2>Results Dashboard</h2>
              <a
                className="link"
                href={`${API_BASE}/api/scan/${results.id}/download`}
              >
                Download JSON Report
              </a>
            </div>
            <div className="summary-grid">
              <SummaryCard title="Total Findings" value={results.summary.total} />
              <SummaryCard title="Critical" value={results.summary.critical} color="critical" />
              <SummaryCard title="High" value={results.summary.high} color="high" />
              <SummaryCard title="Medium" value={results.summary.medium} color="medium" />
              <SummaryCard title="Low" value={results.summary.low} color="low" />
              <SummaryCard title="Secrets" value={results.summary.secrets} />
              <SummaryCard title="SAST" value={results.summary.sast} />
              <SummaryCard title="SCA" value={results.summary.sca} />
              <SummaryCard title="Container" value={results.summary.container} />
            </div>
            <div className="chart">
              <Bar label="Critical" value={results.summary.critical} color="critical" />
              <Bar label="High" value={results.summary.high} color="high" />
              <Bar label="Medium" value={results.summary.medium} color="medium" />
              <Bar label="Low" value={results.summary.low} color="low" />
            </div>
            <div className="table">
              <div className="table-head">
                <span>Severity</span>
                <span>Type</span>
                <span>File</span>
                <span>Description</span>
                <span>Line</span>
              </div>
              {results.vulnerabilities.map((item, index) => (
                <div className="table-row" key={`${item.file}-${index}`}>
                  <span className="severity" style={{ color: severityColors[item.severity] }}>
                    {item.severity}
                  </span>
                  <span>{item.type}</span>
                  <span>{item.file}</span>
                  <span>{item.description}</span>
                  <span>{item.line ?? "-"}</span>
                </div>
              ))}
            </div>
          </section>
        )}

        <section className="panel">
          <h2>Scan History</h2>
          <div className="history">
            {scanHistory.map((scan) => (
              <button
                key={scan.id}
                className="history-item"
                onClick={() => pollStatus(scan.id)}
              >
                <div>
                  <strong>{scan.id}</strong>
                  <span>{scan.status}</span>
                </div>
                <span>{scan.securityGate}</span>
              </button>
            ))}
          </div>
        </section>
      </main>
    </div>
  );
}

function SummaryCard({ title, value, color }) {
  return (
    <div className={`summary-card ${color || ""}`}>
      <span>{title}</span>
      <strong>{value}</strong>
    </div>
  );
}

function Bar({ label, value, color }) {
  return (
    <div className="bar">
      <span>{label}</span>
      <div className="bar-track">
        <div
          className={`bar-fill ${color || ""}`}
          style={{ width: `${Math.min(value * 12, 100)}%` }}
        />
      </div>
      <span>{value}</span>
    </div>
  );
}
