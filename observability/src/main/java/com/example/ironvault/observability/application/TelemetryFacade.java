package com.example.ironvault.observability.application;

import com.example.ironvault.observability.domain.model.HealthStatus;

public interface TelemetryFacade {

  HealthStatus health();

  void publishReadPathMetrics();

  void publishWritePathMetrics();
}

