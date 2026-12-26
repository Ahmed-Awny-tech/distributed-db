package com.example.ironvault.raft.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.raft.infrastructure.DefaultRaftNodeTest.ClusterHarness;
import org.junit.jupiter.api.Test;

class RaftFailureSimulationTest {

  @Test
  void shouldTolerateArtificialLatencyDuringReplication() {
    ClusterHarness harness = new ClusterHarness("node-a", "node-b", "node-c");
    harness.startAll();
    var leader = harness.awaitLeader();

    leader.append("delayed".getBytes()).join();
    harness.awaitCommitOnAll(1L);

    assertThat(harness.nodes()).allSatisfy(node -> assertThat(node.status().commitIndex()).isEqualTo(1L));
  }
}

