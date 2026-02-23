package com.bank.security.dto;

import com.bank.security.model.ScanStatus;
import java.time.Instant;

public record ScanCreateResponse(
    String id,
    ScanStatus status,
    String securityGate,
    Instant createdAt
) {}
