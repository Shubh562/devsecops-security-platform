package com.bank.security.config;

import com.bank.security.service.ScanStore;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {
  @Bean(destroyMethod = "shutdown")
  public ExecutorService scanExecutor() {
    return Executors.newFixedThreadPool(4);
  }

  @Bean
  public ScanStore scanStore() {
    return new ScanStore();
  }
}
