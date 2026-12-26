package com.example.ironvault.raft.benchmark;

import com.example.ironvault.raft.domain.model.ClusterMembership;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.infrastructure.DefaultRandomSource;
import com.example.ironvault.raft.infrastructure.InMemoryPersistentTermStore;
import com.example.ironvault.raft.infrastructure.InMemoryRaftLogStore;
import com.example.ironvault.raft.infrastructure.InMemorySnapshotStore;
import com.example.ironvault.raft.infrastructure.InMemoryStateMachine;
import com.example.ironvault.raft.infrastructure.RaftNodeConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Placeholder benchmark entry point; production microbenchmarking should use JMH once the transport
 * module is wired in.
 */
public final class RaftBenchmarkExample {

  private RaftBenchmarkExample() {}

  /**
   * Prints a brief benchmark wiring note.
   *
   * @param args unused
   */
  public static void main(String[] args) {
    ClusterMembership membership =
        ClusterMembership.ofVoters(
            new LinkedHashSet<>(Set.of(new NodeId("node-1"), new NodeId("node-2"), new NodeId("node-3"))));
    System.out.println(
        "Raft benchmark scaffolding is ready for an in-memory transport-backed JMH harness. "
            + "Example seed payload="
            + new String("benchmark".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8)
            + " membership="
            + membership.votingMembers());
  }
}

