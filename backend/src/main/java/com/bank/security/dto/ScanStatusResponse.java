package com.bank.security.dto;

import com.bank.security.model.ScanStatus;
import java.time.Instant;

public record ScanStatusResponse(
    String id,
    ScanStatus status,
    String securityGate,
    Instant createdAt
) {}
