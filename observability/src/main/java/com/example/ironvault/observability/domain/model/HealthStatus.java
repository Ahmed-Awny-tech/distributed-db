package com.example.ironvault.observability.domain.model;

public record HealthStatus(String component, State state, String details) {

  public enum State {
    UP,
    DEGRADED,
    DOWN
  }
}

