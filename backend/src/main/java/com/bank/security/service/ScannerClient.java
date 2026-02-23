package com.bank.security.service;

import com.bank.security.model.Vulnerability;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ScannerClient {
  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final String scannerUrl;

  public ScannerClient(
      @Value("${scanner.url}") String scannerUrl,
      ObjectMapper objectMapper
  ) {
    this.scannerUrl = scannerUrl;
    this.objectMapper = objectMapper;
    this.httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
  }

  public List<Vulnerability> runScan(String scanId, String path) throws Exception {
    String body =
        objectMapper.createObjectNode()
            .put("scanId", scanId)
            .put("path", path)
            .toString();

    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(scannerUrl + "/scan"))
        .timeout(Duration.ofMinutes(10))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();

    HttpResponse<String> response =
        httpClient.send(request, HttpResponse.BodyHandlers.ofString());

    if (response.statusCode() >= 400) {
      throw new IllegalStateException("Scanner error: " + response.body());
    }

    JsonNode root = objectMapper.readTree(response.body());
    List<Vulnerability> vulnerabilities = new ArrayList<>();
    for (JsonNode node : root.withArray("vulnerabilities")) {
      vulnerabilities.add(new Vulnerability(
          node.path("severity").asText(),
          node.path("type").asText(),
          node.path("file").asText(),
          node.path("description").asText(),
          node.path("line").isMissingNode() ? null : node.path("line").asInt()
      ));
    }
    return vulnerabilities;
  }
}
