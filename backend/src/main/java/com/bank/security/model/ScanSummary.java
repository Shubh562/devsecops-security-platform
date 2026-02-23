package com.bank.security.model;

public record ScanSummary(
    int total,
    int critical,
    int high,
    int medium,
    int low,
    int secrets,
    int sast,
    int sca,
    int container
) {}
