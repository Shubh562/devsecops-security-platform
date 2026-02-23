package com.bank.security.controller;

import com.bank.security.dto.RepoScanRequest;
import com.bank.security.dto.ScanCreateResponse;
import com.bank.security.dto.ScanResultsResponse;
import com.bank.security.dto.ScanStatusResponse;
import com.bank.security.exception.NotFoundException;
import com.bank.security.model.ScanJob;
import com.bank.security.service.ScanService;
import com.bank.security.service.ScanSourceService;
import jakarta.validation.Valid;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/scan")
public class ScanController {
  private final ScanService scanService;
  private final ScanSourceService scanSourceService;

  public ScanController(ScanService scanService, ScanSourceService scanSourceService) {
    this.scanService = scanService;
    this.scanSourceService = scanSourceService;
  }

  @PostMapping("/upload")
  public ScanCreateResponse upload(@RequestParam("file") MultipartFile file) throws Exception {
    ScanJob job = scanService.createJob("UPLOAD:" + file.getOriginalFilename());
    Path scanDir = Path.of(scanService.getScanDataDir(), job.getId());
    Path sourceDir = scanSourceService.saveAndExtractZip(file, scanDir);
    scanService.runAsync(job, sourceDir.toString());
    return new ScanCreateResponse(job.getId(), job.getStatus(), job.getSecurityGate(), job.getCreatedAt());
  }

  @PostMapping("/repo")
  public ScanCreateResponse repo(@Valid @RequestBody RepoScanRequest request) throws Exception {
    ScanJob job = scanService.createJob("REPO:" + request.repoUrl());
    Path scanDir = Path.of(scanService.getScanDataDir(), job.getId());
    Path sourceDir = scanSourceService.cloneRepo(request.repoUrl(), scanDir);
    scanService.runAsync(job, sourceDir.toString());
    return new ScanCreateResponse(job.getId(), job.getStatus(), job.getSecurityGate(), job.getCreatedAt());
  }

  @GetMapping
  public List<ScanStatusResponse> list() {
    return scanService.list().stream()
        .map(job -> new ScanStatusResponse(
            job.getId(),
            job.getStatus(),
            job.getSecurityGate(),
            job.getCreatedAt()
        ))
        .collect(Collectors.toList());
  }

  @GetMapping("/{id}/status")
  public ScanStatusResponse status(@PathVariable String id) {
    ScanJob job = requireJob(id);
    return new ScanStatusResponse(job.getId(), job.getStatus(), job.getSecurityGate(), job.getCreatedAt());
  }

  @GetMapping("/{id}/results")
  public ScanResultsResponse results(@PathVariable String id) {
    ScanJob job = requireJob(id);
    return new ScanResultsResponse(
        job.getId(),
        job.getStatus(),
        job.getSecurityGate(),
        job.getCreatedAt(),
        job.getSource(),
        job.getSummary(),
        job.getVulnerabilities()
    );
  }

  @GetMapping("/{id}/download")
  public ResponseEntity<ByteArrayResource> download(@PathVariable String id) throws Exception {
    ScanJob job = requireJob(id);
    ScanResultsResponse results = new ScanResultsResponse(
        job.getId(),
        job.getStatus(),
        job.getSecurityGate(),
        job.getCreatedAt(),
        job.getSource(),
        job.getSummary(),
        job.getVulnerabilities()
    );
    byte[] payload = new com.fasterxml.jackson.databind.ObjectMapper()
        .writerWithDefaultPrettyPrinter()
        .writeValueAsBytes(results);
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .header("Content-Disposition", "attachment; filename=\"scan-" + id + ".json\"")
        .body(new ByteArrayResource(payload));
  }

  private ScanJob requireJob(String id) {
    ScanJob job = scanService.get(id);
    if (job == null) {
      throw new NotFoundException("Scan job not found");
    }
    return job;
  }
}
