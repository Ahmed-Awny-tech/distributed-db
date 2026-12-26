package com.example.ironvault.observability;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.observability.domain.model.HealthStatus;
import org.junit.jupiter.api.Test;

class ObservabilityContractTest {

  @Test
  void healthStatusShouldExposeItsState() {
    HealthStatus status =
        new HealthStatus("raft-core", HealthStatus.State.UP, "Contracts initialized");
    assertThat(status.state()).isEqualTo(HealthStatus.State.UP);
  }
}

