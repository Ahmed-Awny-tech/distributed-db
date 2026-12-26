package com.example.ironvault.observability.api;

public interface MetricsRegistry {

  void incrementCounter(String name);

  void recordLatency(String name, long latencyNanos);
}

