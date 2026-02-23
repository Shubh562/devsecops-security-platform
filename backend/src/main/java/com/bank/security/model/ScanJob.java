package com.bank.security.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ScanJob {
  private final String id;
  private final Instant createdAt;
  private ScanStatus status;
  private String securityGate;
  private ScanSummary summary;
  private List<Vulnerability> vulnerabilities = new ArrayList<>();
  private String source;

  public ScanJob(String id, Instant createdAt, String source) {
    this.id = id;
    this.createdAt = createdAt;
    this.source = source;
    this.status = ScanStatus.QUEUED;
    this.securityGate = "PENDING";
  }

  public String getId() {
    return id;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public ScanStatus getStatus() {
    return status;
  }

  public void setStatus(ScanStatus status) {
    this.status = status;
  }

  public String getSecurityGate() {
    return securityGate;
  }

  public void setSecurityGate(String securityGate) {
    this.securityGate = securityGate;
  }

  public ScanSummary getSummary() {
    return summary;
  }

  public void setSummary(ScanSummary summary) {
    this.summary = summary;
  }

  public List<Vulnerability> getVulnerabilities() {
    return vulnerabilities;
  }

  public void setVulnerabilities(List<Vulnerability> vulnerabilities) {
    this.vulnerabilities = vulnerabilities;
  }

  public String getSource() {
    return source;
  }
}
