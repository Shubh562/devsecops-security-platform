package com.bank.security.service;

import com.bank.security.model.ScanJob;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ScanStore {
  private final Map<String, ScanJob> store = new ConcurrentHashMap<>();

  public void save(ScanJob job) {
    store.put(job.getId(), job);
  }

  public ScanJob get(String id) {
    return store.get(id);
  }

  public Collection<ScanJob> all() {
    return store.values();
  }
}
