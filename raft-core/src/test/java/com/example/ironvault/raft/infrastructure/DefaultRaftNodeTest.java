package com.example.ironvault.raft.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.raft.api.RaftNode;
import com.example.ironvault.raft.domain.model.ClusterMembership;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RaftRole;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DefaultRaftNodeTest {

  @Test
  void shouldElectSingleLeaderAndReplicateCommands() {
    ClusterHarness harness = new ClusterHarness("node-a", "node-b", "node-c");
    harness.startAll();
    RaftNode leader = harness.awaitLeader();

    leader.append("set-x".getBytes(StandardCharsets.UTF_8)).join();
    harness.awaitCommitOnAll(1L);

    assertThat(harness.nodes()).allSatisfy(node -> assertThat(node.status().commitIndex()).isGreaterThanOrEqualTo(1L));
    assertThat(harness.stateMachines())
        .allSatisfy(machine -> assertThat(machine.appliedCommandCount()).isEqualTo(1));
  }

  @Test
  void shouldRecoverLeadershipAfterLeaderIsolation() {
    ClusterHarness harness = new ClusterHarness("node-a", "node-b", "node-c");
    harness.startAll();
    RaftNode initialLeader = harness.awaitLeader();

    harness.isolate(initialLeader.nodeId());
    RaftNode newLeader = harness.awaitLeaderExcluding(initialLeader.nodeId());

    newLeader.append("survive".getBytes(StandardCharsets.UTF_8)).join();
    harness.awaitCommittedOnMajority(1L);

    assertThat(newLeader.status().role()).isEqualTo(RaftRole.LEADER);
  }

  @Test
  void shouldInstallSnapshotsOnLaggingFollower() {
    ClusterHarness harness = new ClusterHarness("node-a", "node-b", "node-c");
    harness.startAll();
    RaftNode leader = harness.awaitLeader();
    NodeId laggingFollower = harness.anyFollower(leader.nodeId()).nodeId();

    harness.isolate(laggingFollower);
    for (int index = 0; index < 300; index++) {
      leader.append(("cmd-" + index).getBytes(StandardCharsets.UTF_8)).join();
    }
    harness.heal();
    harness.awaitCommitOnAll(300L);

    assertThat(harness.node(laggingFollower).status().snapshotIndex()).isGreaterThan(0L);
  }

  @Test
  void shouldReplicateMembershipChanges() {
    ClusterHarness harness = new ClusterHarness("node-a", "node-b", "node-c");
    harness.startAll();
    RaftNode leader = harness.awaitLeader();

    harness.addNode("node-d");
    leader.addVotingMember(new NodeId("node-d")).join();
    harness.awaitMembershipSize(4);

    assertThat(harness.nodes())
        .allSatisfy(node -> assertThat(node.membership().votingMembers()).hasSize(4));
  }

  static final class ClusterHarness {

    private final InMemoryRaftTransport transport = new InMemoryRaftTransport();
    private final java.util.Map<NodeId, DefaultRaftNode> nodes = new java.util.LinkedHashMap<>();
    private final java.util.Map<NodeId, InMemoryStateMachine> stateMachines = new java.util.LinkedHashMap<>();

    ClusterHarness(String... ids) {
      LinkedHashSet<NodeId> nodeIds = new LinkedHashSet<>();
      for (String id : ids) {
        nodeIds.add(new NodeId(id));
      }
      ClusterMembership membership = ClusterMembership.ofVoters(nodeIds);
      for (NodeId nodeId : nodeIds) {
        addNodeInternal(nodeId, membership);
      }
    }

    void addNode(String id) {
      NodeId nodeId = new NodeId(id);
      addNodeInternal(nodeId, nodes.values().iterator().next().membership().withLearner(nodeId));
      node(nodeId).start().join();
    }

    private void addNodeInternal(NodeId nodeId, ClusterMembership membership) {
      InMemoryStateMachine stateMachine = new InMemoryStateMachine();
      DefaultRaftNode node =
          new DefaultRaftNode(
              nodeId,
              membership,
              new InMemoryPersistentTermStore(),
              new InMemoryRaftLogStore(),
              transport,
              stateMachine,
              new InMemorySnapshotStore(),
              new RaftNodeConfiguration(
                  java.time.Duration.ofMillis(20),
                  java.time.Duration.ofMillis(40),
                  java.time.Duration.ofMillis(10),
                  32,
                  4096,
                  64),
              new TestRandomSource(0, 5, 10, 15, 20, 25));
      nodes.put(nodeId, node);
      stateMachines.put(nodeId, stateMachine);
      transport.register(node);
    }

    void startAll() {
      nodes.values().forEach(node -> node.start().join());
    }

    List<DefaultRaftNode> nodes() {
      return List.copyOf(nodes.values());
    }

    List<InMemoryStateMachine> stateMachines() {
      return List.copyOf(stateMachines.values());
    }

    DefaultRaftNode node(NodeId nodeId) {
      return nodes.get(nodeId);
    }

    DefaultRaftNode awaitLeader() {
      return awaitLeaderExcluding(null);
    }

    DefaultRaftNode awaitLeaderExcluding(NodeId excluded) {
      long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
      while (System.nanoTime() < deadline) {
        for (DefaultRaftNode node : nodes.values()) {
          if ((excluded == null || !node.nodeId().equals(excluded))
              && node.status().role() == RaftRole.LEADER) {
            return node;
          }
        }
        sleep(20L);
      }
      throw new AssertionError("Leader was not elected in time");
    }

    DefaultRaftNode anyFollower(NodeId leaderId) {
      return nodes.values().stream()
          .filter(node -> !node.nodeId().equals(leaderId))
          .findFirst()
          .orElseThrow();
    }

    void isolate(NodeId nodeId) {
      for (NodeId other : nodes.keySet()) {
        if (!other.equals(nodeId)) {
          transport.dropBothDirections(nodeId, other);
        }
      }
    }

    void heal() {
      transport.heal();
    }

    void awaitCommitOnAll(long index) {
      long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
      while (System.nanoTime() < deadline) {
        boolean done = nodes.values().stream().allMatch(node -> node.status().commitIndex() >= index);
        if (done) {
          return;
        }
        sleep(20L);
      }
      throw new AssertionError("Cluster did not commit index " + index + " on all nodes");
    }

    void awaitCommittedOnMajority(long index) {
      long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
      while (System.nanoTime() < deadline) {
        long committed =
            nodes.values().stream().filter(node -> node.status().commitIndex() >= index).count();
        if (committed >= 2) {
          return;
        }
        sleep(20L);
      }
      throw new AssertionError("Majority did not commit index " + index);
    }

    void awaitMembershipSize(int size) {
      long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
      while (System.nanoTime() < deadline) {
        boolean done =
            nodes.values().stream()
                .allMatch(node -> node.membership().votingMembers().size() == size);
        if (done) {
          return;
        }
        sleep(20L);
      }
      throw new AssertionError("Membership size did not converge");
    }

    private static void sleep(long millis) {
      try {
        Thread.sleep(millis);
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        throw new AssertionError(exception);
      }
    }
  }
}

