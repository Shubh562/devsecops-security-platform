package com.bank.security.service;

import com.bank.security.model.ScanJob;
import com.bank.security.model.ScanStatus;
import com.bank.security.model.ScanSummary;
import com.bank.security.model.Vulnerability;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ScanService {
  private final ScanStore scanStore;
  private final ExecutorService executorService;
  private final ScannerClient scannerClient;
  private final String scanDataDir;

  public ScanService(
      ScanStore scanStore,
      ExecutorService executorService,
      ScannerClient scannerClient,
      @Value("${scanner.dataDir}") String scanDataDir
  ) {
    this.scanStore = scanStore;
    this.executorService = executorService;
    this.scannerClient = scannerClient;
    this.scanDataDir = scanDataDir;
  }

  public ScanJob createJob(String source) {
    String id = UUID.randomUUID().toString();
    ScanJob job = new ScanJob(id, Instant.now(), source);
    scanStore.save(job);
    return job;
  }

  public void runAsync(ScanJob job, String scanPath) {
    executorService.submit(() -> {
      job.setStatus(ScanStatus.RUNNING);
      job.setSecurityGate("RUNNING");
      try {
        List<Vulnerability> vulnerabilities = scannerClient.runScan(job.getId(), scanPath);
        job.setVulnerabilities(vulnerabilities);
        job.setSummary(buildSummary(vulnerabilities));
        boolean blocked = isBlocked(vulnerabilities);
        job.setSecurityGate(blocked ? "BLOCKED" : "APPROVED");
        job.setStatus(ScanStatus.COMPLETED);
      } catch (Exception ex) {
        job.setStatus(ScanStatus.FAILED);
        job.setSecurityGate("BLOCKED");
      }
    });
  }

  public ScanJob get(String id) {
    return scanStore.get(id);
  }

  public List<ScanJob> list() {
    return scanStore.all().stream()
        .sorted(Comparator.comparing(ScanJob::getCreatedAt).reversed())
        .collect(Collectors.toList());
  }

  public String getScanDataDir() {
    return scanDataDir;
  }

  private boolean isBlocked(List<Vulnerability> vulnerabilities) {
    return vulnerabilities.stream().anyMatch(vuln -> {
      String severity = vuln.severity();
      return "CRITICAL".equalsIgnoreCase(severity)
          || "HIGH".equalsIgnoreCase(severity)
          || "SECRET".equalsIgnoreCase(vuln.type());
    });
  }

  private ScanSummary buildSummary(List<Vulnerability> vulnerabilities) {
    int critical = countSeverity(vulnerabilities, "CRITICAL");
    int high = countSeverity(vulnerabilities, "HIGH");
    int medium = countSeverity(vulnerabilities, "MEDIUM");
    int low = countSeverity(vulnerabilities, "LOW");
    int secrets = countType(vulnerabilities, "SECRET");
    int sast = countType(vulnerabilities, "SAST");
    int sca = countType(vulnerabilities, "SCA");
    int container = countType(vulnerabilities, "CONTAINER");
    return new ScanSummary(
        vulnerabilities.size(),
        critical,
        high,
        medium,
        low,
        secrets,
        sast,
        sca,
        container
    );
  }

  private int countSeverity(List<Vulnerability> vulnerabilities, String severity) {
    return (int) vulnerabilities.stream()
        .filter(v -> severity.equalsIgnoreCase(v.severity()))
        .count();
  }

  private int countType(List<Vulnerability> vulnerabilities, String type) {
    return (int) vulnerabilities.stream()
        .filter(v -> type.equalsIgnoreCase(v.type()))
        .count();
  }
}
