package com.bank.security.dto;

import jakarta.validation.constraints.NotBlank;

public record RepoScanRequest(@NotBlank String repoUrl) {}
