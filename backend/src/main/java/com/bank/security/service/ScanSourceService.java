package com.bank.security.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ScanSourceService {
  public Path saveAndExtractZip(MultipartFile file, Path targetDir) throws IOException {
    Files.createDirectories(targetDir);
    Path zipPath = targetDir.resolve("source.zip");
    try (InputStream inputStream = file.getInputStream()) {
      Files.copy(inputStream, zipPath, StandardCopyOption.REPLACE_EXISTING);
    }
    Path extractDir = targetDir.resolve("source");
    unzip(zipPath, extractDir);
    return extractDir;
  }

  public Path cloneRepo(String repoUrl, Path targetDir) throws IOException, InterruptedException {
    Files.createDirectories(targetDir);
    Path repoDir = targetDir.resolve("source");
    ProcessBuilder processBuilder =
        new ProcessBuilder("git", "clone", "--depth", "1", repoUrl, repoDir.toString());
    processBuilder.redirectErrorStream(true);
    Process process = processBuilder.start();
    int exitCode = process.waitFor();
    if (exitCode != 0) {
      throw new IllegalStateException("Git clone failed with exit code " + exitCode);
    }
    return repoDir;
  }

  private void unzip(Path zipFile, Path targetDir) throws IOException {
    Files.createDirectories(targetDir);
    try (ZipInputStream zipInputStream = new ZipInputStream(Files.newInputStream(zipFile))) {
      ZipEntry entry;
      while ((entry = zipInputStream.getNextEntry()) != null) {
        Path entryPath = targetDir.resolve(entry.getName()).normalize();
        if (!entryPath.startsWith(targetDir)) {
          throw new IOException("Invalid zip entry");
        }
        if (entry.isDirectory()) {
          Files.createDirectories(entryPath);
        } else {
          Files.createDirectories(entryPath.getParent());
          Files.copy(zipInputStream, entryPath, StandardCopyOption.REPLACE_EXISTING);
        }
        zipInputStream.closeEntry();
      }
    }
  }
}
