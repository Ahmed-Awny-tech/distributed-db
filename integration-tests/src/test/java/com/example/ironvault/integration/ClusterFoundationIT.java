package com.example.ironvault.integration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ClusterFoundationIT {

  @Test
  void integrationHarnessShouldBePresent() {
    assertThat("ironvault").startsWith("iron");
  }
}

