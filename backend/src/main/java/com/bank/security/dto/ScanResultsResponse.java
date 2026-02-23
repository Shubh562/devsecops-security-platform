package com.bank.security.dto;

import com.bank.security.model.ScanSummary;
import com.bank.security.model.ScanStatus;
import com.bank.security.model.Vulnerability;
import java.time.Instant;
import java.util.List;

public record ScanResultsResponse(
    String id,
    ScanStatus status,
    String securityGate,
    Instant createdAt,
    String source,
    ScanSummary summary,
    List<Vulnerability> vulnerabilities
) {}
