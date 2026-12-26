package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.api.RaftNode;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.ClusterMembership;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.LogEntry;
import com.example.ironvault.raft.domain.model.MembershipChange;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RaftRole;
import com.example.ironvault.raft.domain.model.RaftStatus;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import com.example.ironvault.raft.domain.model.TermState;
import com.example.ironvault.raft.domain.port.PersistentTermStore;
import com.example.ironvault.raft.domain.port.RaftLogStore;
import com.example.ironvault.raft.domain.port.RaftTransport;
import com.example.ironvault.raft.domain.port.RandomSource;
import com.example.ironvault.raft.domain.port.SnapshotStore;
import com.example.ironvault.raft.domain.port.StateMachine;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe Raft node implementation with leader election, replication, snapshots, and
 * membership changes.
 */
public final class DefaultRaftNode implements RaftNode {

  private final NodeId nodeId;
  private final PersistentTermStore termStore;
  private final InMemoryRaftLogStore logStore;
  private final RaftTransport transport;
  private final StateMachine stateMachine;
  private final SnapshotStore snapshotStore;
  private final RaftNodeConfiguration configuration;
  private final RandomSource randomSource;
  private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
  private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
  private final Map<NodeId, Long> nextIndexByFollower = new HashMap<>();
  private final Map<NodeId, Long> matchIndexByFollower = new HashMap<>();
  private final Map<String, SnapshotInstallBuffer> inboundSnapshots = new HashMap<>();
  private final Map<Long, CompletableFuture<LogEntry>> pendingCommits = new ConcurrentHashMap<>();
  private final AtomicBoolean running = new AtomicBoolean(false);

  private ClusterMembership membership;
  private RaftRole role = RaftRole.FOLLOWER;
  private NodeId leaderId;
  private long currentTerm;
  private NodeId votedFor;
  private long commitIndex;
  private long lastAppliedIndex;
  private long electionDeadlineNanos;
  private long lastHeartbeatAtNanos;
  private volatile long logicalClockNanos;

  /**
   * Creates a Raft node.
   *
   * @param nodeId local node id
   * @param initialMembership initial cluster membership
   * @param termStore persistent term store
   * @param logStore log store
   * @param transport network transport
   * @param stateMachine state machine
   * @param snapshotStore snapshot store
   * @param configuration runtime configuration
   * @param randomSource election-timeout random source
   */
  public DefaultRaftNode(
      NodeId nodeId,
      ClusterMembership initialMembership,
      PersistentTermStore termStore,
      InMemoryRaftLogStore logStore,
      RaftTransport transport,
      StateMachine stateMachine,
      SnapshotStore snapshotStore,
      RaftNodeConfiguration configuration,
      RandomSource randomSource) {
    this.nodeId = Objects.requireNonNull(nodeId, "nodeId");
    this.membership = Objects.requireNonNull(initialMembership, "initialMembership");
    this.termStore = Objects.requireNonNull(termStore, "termStore");
    this.logStore = Objects.requireNonNull(logStore, "logStore");
    this.transport = Objects.requireNonNull(transport, "transport");
    this.stateMachine = Objects.requireNonNull(stateMachine, "stateMachine");
    this.snapshotStore = Objects.requireNonNull(snapshotStore, "snapshotStore");
    this.configuration = Objects.requireNonNull(configuration, "configuration");
    this.randomSource = Objects.requireNonNull(randomSource, "randomSource");
    restorePersistentState();
  }

  @Override
  public NodeId nodeId() {
    return nodeId;
  }

  @Override
  public ClusterMembership membership() {
    lock.readLock().lock();
    try {
      return membership;
    } finally {
      lock.readLock().unlock();
    }
  }

  @Override
  public CompletableFuture<Void> start() {
    return CompletableFuture.runAsync(
        () -> {
          if (!running.compareAndSet(false, true)) {
            return;
          }
          lock.writeLock().lock();
          try {
            resetElectionDeadline();
          } finally {
            lock.writeLock().unlock();
          }
          scheduler.scheduleWithFixedDelay(this::runSchedulerTick, 10L, 10L, TimeUnit.MILLISECONDS);
        },
        executor);
  }

  @Override
  public CompletableFuture<Void> stop() {
    return CompletableFuture.runAsync(
        () -> {
          running.set(false);
          scheduler.shutdownNow();
        },
        executor);
  }

  @Override
  public CompletableFuture<LogEntry> append(byte[] payload) {
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            return appendCommand(payload);
          } catch (Exception exception) {
            throw new CompletionException(exception);
          }
        },
        executor);
  }

  @Override
  public CompletableFuture<Void> addVotingMember(NodeId targetNodeId) {
    return appendMembershipChange(new MembershipChange(MembershipChange.Type.ADD_LEARNER, targetNodeId))
        .thenCompose(ignored -> appendMembershipChange(new MembershipChange(MembershipChange.Type.PROMOTE_LEARNER, targetNodeId)));
  }

  @Override
  public CompletableFuture<Void> removeMember(NodeId targetNodeId) {
    return appendMembershipChange(new MembershipChange(MembershipChange.Type.REMOVE_MEMBER, targetNodeId));
  }

  @Override
  public CompletableFuture<SnapshotDescriptor> createSnapshot() {
    return CompletableFuture.supplyAsync(
        () -> {
          lock.writeLock().lock();
          try {
            return createSnapshotInternal();
          } finally {
            lock.writeLock().unlock();
          }
        },
        executor);
  }

  @Override
  public CompletableFuture<RequestVoteResponse> requestVote(RequestVoteRequest request) {
    return CompletableFuture.supplyAsync(() -> handleRequestVote(request), executor);
  }

  @Override
  public CompletableFuture<AppendEntriesResponse> appendEntries(AppendEntriesRequest request) {
    return CompletableFuture.supplyAsync(() -> handleAppendEntries(request), executor);
  }

  @Override
  public CompletableFuture<InstallSnapshotResponse> installSnapshot(InstallSnapshotRequest request) {
    return CompletableFuture.supplyAsync(() -> handleInstallSnapshot(request), executor);
  }

  @Override
  public Optional<NodeId> knownLeader() {
    lock.readLock().lock();
    try {
      return Optional.ofNullable(leaderId);
    } finally {
      lock.readLock().unlock();
    }
  }

  @Override
  public List<LogEntry> readCommittedLog() {
    lock.readLock().lock();
    try {
      return logStore.committedThrough(commitIndex);
    } finally {
      lock.readLock().unlock();
    }
  }

  @Override
  public RaftStatus status() {
    lock.readLock().lock();
    try {
      return new RaftStatus(
          nodeId,
          role,
          currentTerm,
          leaderId,
          commitIndex,
          lastAppliedIndex,
          logStore.lastIndex(),
          logStore.snapshotIndex(),
          membership,
          Map.copyOf(matchIndexByFollower));
    } finally {
      lock.readLock().unlock();
    }
  }

  @Override
  public void close() {
    running.set(false);
    scheduler.shutdownNow();
    executor.shutdown();
  }

  private void runSchedulerTick() {
    if (!running.get()) {
      return;
    }
    logicalClockNanos += TimeUnit.MILLISECONDS.toNanos(10L);
    try {
      boolean shouldStartElection = false;
      boolean shouldHeartbeat = false;
      lock.writeLock().lock();
      try {
        if (role == RaftRole.LEADER) {
          shouldHeartbeat =
              logicalClockNanos - lastHeartbeatAtNanos
                  >= configuration.heartbeatInterval().toNanos();
        } else {
          shouldStartElection = logicalClockNanos >= electionDeadlineNanos;
        }
      } finally {
        lock.writeLock().unlock();
      }
      if (shouldStartElection) {
        runElection().join();
      } else if (shouldHeartbeat) {
        replicateToFollowers(true).join();
      }
    } catch (RuntimeException exception) {
      // Production runtime would route this to observability; the scheduler must stay alive.
    }
  }

  private CompletableFuture<Void> runElection() {
    RequestVoteRequest request;
    Set<NodeId> voters;
    long electionTerm;
    lock.writeLock().lock();
    try {
      if (role == RaftRole.LEADER) {
        return CompletableFuture.completedFuture(null);
      }
      role = RaftRole.CANDIDATE;
      currentTerm++;
      votedFor = nodeId;
      leaderId = null;
      termStore.persistTerm(currentTerm, nodeId);
      resetElectionDeadline();
      request = new RequestVoteRequest(nodeId, currentTerm, logStore.lastIndex(), logStore.lastTerm());
      voters = new HashSet<>(membership.votingMembers());
      electionTerm = currentTerm;
    } finally {
      lock.writeLock().unlock();
    }

    List<CompletableFuture<RequestVoteResponse>> futures = new ArrayList<>();
    for (NodeId target : voters) {
      if (!target.equals(nodeId)) {
        futures.add(transport.requestVote(target, request));
      }
    }

    return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
        .handle(
            (ignored, throwable) -> {
              int granted = 1;
              long highestTerm = electionTerm;
              for (CompletableFuture<RequestVoteResponse> future : futures) {
                try {
                  RequestVoteResponse response = future.join();
                  highestTerm = Math.max(highestTerm, response.term());
                  if (response.voteGranted()) {
                    granted++;
                  }
                } catch (CompletionException ignoredException) {
                  // treat RPC failure as a lost vote
                }
              }
              lock.writeLock().lock();
              try {
                if (highestTerm > currentTerm) {
                  stepDown(highestTerm, null);
                  return null;
                }
                if (role == RaftRole.CANDIDATE
                    && currentTerm == electionTerm
                    && granted >= membership.quorumSize()) {
                  becomeLeader();
                }
                return null;
              } finally {
                lock.writeLock().unlock();
              }
            });
  }

  private LogEntry appendCommand(byte[] payload) {
    LogEntry entry;
    lock.writeLock().lock();
    try {
      ensureLeader();
      entry = new LogEntry(logStore.lastIndex() + 1, currentTerm, payload, LogEntry.EntryKind.COMMAND);
      logStore.append(List.of(entry));
      pendingCommits.put(entry.index(), new CompletableFuture<>());
      matchIndexByFollower.put(nodeId, entry.index());
    } finally {
      lock.writeLock().unlock();
    }
    replicateToFollowers(false).join();
    return pendingCommits.get(entry.index()).join();
  }

  private CompletableFuture<Void> appendMembershipChange(MembershipChange membershipChange) {
    return CompletableFuture.runAsync(
        () -> {
          LogEntry entry;
          lock.writeLock().lock();
          try {
            ensureLeader();
            entry =
                new LogEntry(
                    logStore.lastIndex() + 1,
                    currentTerm,
                    membershipChange.encode(),
                    LogEntry.EntryKind.CONFIGURATION_CHANGE);
            logStore.append(List.of(entry));
            pendingCommits.put(entry.index(), new CompletableFuture<>());
            matchIndexByFollower.put(nodeId, entry.index());
          } finally {
            lock.writeLock().unlock();
          }
          replicateToFollowers(false).join();
          pendingCommits.get(entry.index()).join();
        },
        executor);
  }

  private CompletableFuture<Void> replicateToFollowers(boolean heartbeatOnly) {
    Map<NodeId, CompletableFuture<Void>> futures = new HashMap<>();
    lock.readLock().lock();
    try {
      if (role != RaftRole.LEADER) {
        return CompletableFuture.completedFuture(null);
      }
      lastHeartbeatAtNanos = logicalClockNanos;
      for (NodeId follower : membership.allMembers()) {
        if (!follower.equals(nodeId)) {
          futures.put(follower, replicateToFollower(follower, heartbeatOnly));
        }
      }
    } finally {
      lock.readLock().unlock();
    }
    return CompletableFuture.allOf(futures.values().toArray(CompletableFuture[]::new));
  }

  private CompletableFuture<Void> replicateToFollower(NodeId follower, boolean heartbeatOnly) {
    return CompletableFuture.runAsync(
        () -> {
          while (running.get()) {
            long followerNextIndex;
            long currentSnapshotIndex;
            Optional<SnapshotStore.StoredSnapshot> latestSnapshot;
            AppendEntriesRequest request = null;
            lock.readLock().lock();
            try {
              if (role != RaftRole.LEADER) {
                return;
              }
              followerNextIndex = nextIndexByFollower.getOrDefault(follower, logStore.lastIndex() + 1);
              currentSnapshotIndex = logStore.snapshotIndex();
              latestSnapshot = snapshotStore.loadLatest();
              if (followerNextIndex <= currentSnapshotIndex && latestSnapshot.isPresent()) {
                // snapshot path below
              } else {
                long previousIndex = followerNextIndex - 1;
                long previousTerm =
                    previousIndex == currentSnapshotIndex
                        ? logStore.snapshotTerm()
                        : logStore.get(previousIndex).map(LogEntry::term).orElse(0L);
                List<LogEntry> entries =
                    heartbeatOnly
                        ? List.of()
                        : logStore.slice(followerNextIndex, configuration.maxAppendEntriesBatchSize());
                request =
                    new AppendEntriesRequest(
                        nodeId, currentTerm, previousIndex, previousTerm, entries, commitIndex);
              }
            } finally {
              lock.readLock().unlock();
            }

            if (request == null) {
              sendSnapshotToFollower(follower, latestSnapshot.orElseThrow()).join();
              continue;
            }

            AppendEntriesResponse response = transport.appendEntries(follower, request).join();
            boolean retry = false;
            lock.writeLock().lock();
            try {
              if (response.term() > currentTerm) {
                stepDown(response.term(), null);
                return;
              }
              if (role != RaftRole.LEADER) {
                return;
              }
              if (response.success()) {
                matchIndexByFollower.put(follower, response.matchIndex());
                nextIndexByFollower.put(follower, response.matchIndex() + 1);
                advanceCommitIndexIfQuorum();
                return;
              }
              long decremented = Math.max(logStore.snapshotIndex() + 1, response.rejectHintIndex());
              if (decremented == nextIndexByFollower.getOrDefault(follower, decremented)) {
                decremented = Math.max(logStore.snapshotIndex() + 1, decremented - 1);
              }
              nextIndexByFollower.put(follower, decremented);
              retry = true;
            } finally {
              lock.writeLock().unlock();
            }
            if (!retry) {
              return;
            }
          }
        },
        executor);
  }

  private CompletableFuture<Void> sendSnapshotToFollower(
      NodeId follower, SnapshotStore.StoredSnapshot storedSnapshot) {
    return CompletableFuture.runAsync(
        () -> {
          byte[] bytes = storedSnapshot.snapshotBytes();
          SnapshotDescriptor descriptor = storedSnapshot.descriptor();
          for (int offset = 0; offset < bytes.length; offset += configuration.snapshotChunkSizeBytes()) {
            int length = Math.min(configuration.snapshotChunkSizeBytes(), bytes.length - offset);
            byte[] chunk = java.util.Arrays.copyOfRange(bytes, offset, offset + length);
            boolean done = offset + length >= bytes.length;
            InstallSnapshotRequest request =
                new InstallSnapshotRequest(nodeId, currentTerm, descriptor, offset, chunk, done);
            InstallSnapshotResponse response = transport.installSnapshot(follower, request).join();
            lock.writeLock().lock();
            try {
              if (response.term() > currentTerm) {
                stepDown(response.term(), null);
                return;
              }
              if (done && response.accepted()) {
                matchIndexByFollower.put(follower, descriptor.lastIncludedIndex());
                nextIndexByFollower.put(follower, descriptor.lastIncludedIndex() + 1);
              }
            } finally {
              lock.writeLock().unlock();
            }
          }
        },
        executor);
  }

  private RequestVoteResponse handleRequestVote(RequestVoteRequest request) {
    lock.writeLock().lock();
    try {
      if (request.term() < currentTerm) {
        return new RequestVoteResponse(nodeId, currentTerm, false);
      }
      if (request.term() > currentTerm) {
        stepDown(request.term(), null);
      }
      boolean candidateIsUpToDate =
          request.lastLogTerm() > logStore.lastTerm()
              || (request.lastLogTerm() == logStore.lastTerm()
                  && request.lastLogIndex() >= logStore.lastIndex());
      boolean canVote =
          (votedFor == null || votedFor.equals(request.candidateId())) && candidateIsUpToDate;
      if (canVote) {
        votedFor = request.candidateId();
        termStore.persistTerm(currentTerm, votedFor);
        resetElectionDeadline();
      }
      return new RequestVoteResponse(nodeId, currentTerm, canVote);
    } finally {
      lock.writeLock().unlock();
    }
  }

  private AppendEntriesResponse handleAppendEntries(AppendEntriesRequest request) {
    lock.writeLock().lock();
    try {
      if (request.term() < currentTerm) {
        return new AppendEntriesResponse(nodeId, currentTerm, false, logStore.lastIndex(), logStore.lastIndex());
      }
      if (request.term() > currentTerm || role != RaftRole.FOLLOWER) {
        stepDown(request.term(), request.leaderId());
      } else {
        leaderId = request.leaderId();
      }
      resetElectionDeadline();

      if (request.prevLogIndex() < logStore.snapshotIndex()) {
        return new AppendEntriesResponse(nodeId, currentTerm, false, logStore.lastIndex(), logStore.snapshotIndex() + 1);
      }
      long localPrevTerm =
          request.prevLogIndex() == logStore.snapshotIndex()
              ? logStore.snapshotTerm()
              : logStore.get(request.prevLogIndex()).map(LogEntry::term).orElse(-1L);
      if (localPrevTerm != request.prevLogTerm()) {
        long rejectHint = Math.max(logStore.snapshotIndex() + 1, request.prevLogIndex() - 1);
        return new AppendEntriesResponse(nodeId, currentTerm, false, logStore.lastIndex(), rejectHint);
      }

      for (LogEntry incoming : request.entries()) {
        Optional<LogEntry> existing = logStore.get(incoming.index());
        if (existing.isPresent() && existing.orElseThrow().term() != incoming.term()) {
          logStore.truncateFrom(incoming.index());
        }
        if (logStore.get(incoming.index()).isEmpty()) {
          logStore.append(List.of(incoming));
        }
      }
      if (request.leaderCommitIndex() > commitIndex) {
        commitIndex = Math.min(request.leaderCommitIndex(), logStore.lastIndex());
        termStore.persistCommitIndex(commitIndex);
      }
      applyCommittedEntries();
      return new AppendEntriesResponse(nodeId, currentTerm, true, logStore.lastIndex(), logStore.lastIndex());
    } finally {
      lock.writeLock().unlock();
    }
  }

  private InstallSnapshotResponse handleInstallSnapshot(InstallSnapshotRequest request) {
    lock.writeLock().lock();
    try {
      if (request.term() < currentTerm) {
        return new InstallSnapshotResponse(nodeId, currentTerm, false, lastAppliedIndex);
      }
      if (request.term() > currentTerm || role != RaftRole.FOLLOWER) {
        stepDown(request.term(), request.leaderId());
      } else {
        leaderId = request.leaderId();
      }
      resetElectionDeadline();

      SnapshotInstallBuffer buffer =
          inboundSnapshots.computeIfAbsent(
              request.snapshotDescriptor().snapshotId(),
              ignored -> new SnapshotInstallBuffer(request.snapshotDescriptor()));
      buffer.append(request.offset(), request.chunkBytes());
      if (request.done()) {
        SnapshotDescriptor descriptor = request.snapshotDescriptor();
        snapshotStore.save(descriptor, buffer.bytes());
        stateMachine.installSnapshot(descriptor, buffer.bytes());
        logStore.installSnapshotBoundary(descriptor.lastIncludedIndex(), descriptor.lastIncludedTerm());
        membership = descriptor.membership();
        commitIndex = Math.max(commitIndex, descriptor.lastIncludedIndex());
        lastAppliedIndex = Math.max(lastAppliedIndex, descriptor.lastIncludedIndex());
        termStore.persistCommitIndex(commitIndex);
        termStore.persistLastApplied(lastAppliedIndex);
        inboundSnapshots.remove(request.snapshotDescriptor().snapshotId());
      }
      return new InstallSnapshotResponse(nodeId, currentTerm, true, lastAppliedIndex);
    } finally {
      lock.writeLock().unlock();
    }
  }

  private SnapshotDescriptor createSnapshotInternal() {
    if (lastAppliedIndex == 0L) {
      throw new IllegalStateException("No applied entries are available for snapshotting");
    }
    long snapshotTerm =
        logStore.get(lastAppliedIndex).map(LogEntry::term).orElse(logStore.snapshotTerm());
    String snapshotId = nodeId.value() + "-snapshot-" + lastAppliedIndex;
    SnapshotDescriptor descriptor =
        new SnapshotDescriptor(lastAppliedIndex, snapshotTerm, snapshotId, 0L, membership);
    byte[] snapshotBytes = stateMachine.snapshot(snapshotId, lastAppliedIndex, snapshotTerm);
    SnapshotDescriptor finalized =
        new SnapshotDescriptor(
            descriptor.lastIncludedIndex(),
            descriptor.lastIncludedTerm(),
            descriptor.snapshotId(),
            snapshotBytes.length,
            descriptor.membership());
    snapshotStore.save(finalized, snapshotBytes);
    logStore.pruneThrough(lastAppliedIndex);
    return finalized;
  }

  private void advanceCommitIndexIfQuorum() {
    List<Long> replicated = new ArrayList<>(matchIndexByFollower.values());
    replicated.add(logStore.lastIndex());
    replicated.sort(Comparator.naturalOrder());
    long candidate = replicated.get(Math.max(0, replicated.size() - membership.quorumSize()));
    Optional<LogEntry> entry = logStore.get(candidate);
    if (candidate > commitIndex && entry.isPresent() && entry.orElseThrow().term() == currentTerm) {
      commitIndex = candidate;
      termStore.persistCommitIndex(commitIndex);
      applyCommittedEntries();
    }
  }

  private void applyCommittedEntries() {
    while (lastAppliedIndex < commitIndex) {
      lastAppliedIndex++;
      LogEntry entry = logStore.get(lastAppliedIndex).orElseThrow();
      if (entry.entryKind() == LogEntry.EntryKind.CONFIGURATION_CHANGE) {
        membership = MembershipChange.decode(entry.payload()).applyTo(membership);
        if (role == RaftRole.LEADER) {
          initializeLeaderReplicationState();
        }
      } else if (entry.entryKind() == LogEntry.EntryKind.COMMAND) {
        stateMachine.apply(entry);
      }
      termStore.persistLastApplied(lastAppliedIndex);
      CompletableFuture<LogEntry> commitFuture = pendingCommits.remove(entry.index());
      if (commitFuture != null) {
        commitFuture.complete(entry);
      }
    }
    if (logStore.lastIndex() - logStore.snapshotIndex() >= configuration.snapshotThresholdEntries()) {
      createSnapshotInternal();
    }
  }

  private void becomeLeader() {
    role = RaftRole.LEADER;
    leaderId = nodeId;
    votedFor = null;
    initializeLeaderReplicationState();
    LogEntry noop =
        new LogEntry(logStore.lastIndex() + 1, currentTerm, new byte[0], LogEntry.EntryKind.NO_OP);
    logStore.append(List.of(noop));
    matchIndexByFollower.put(nodeId, noop.index());
    replicateToFollowers(false);
  }

  private void initializeLeaderReplicationState() {
    nextIndexByFollower.clear();
    matchIndexByFollower.clear();
    long nextIndex = logStore.lastIndex() + 1;
    for (NodeId member : membership.allMembers()) {
      if (!member.equals(nodeId)) {
        nextIndexByFollower.put(member, nextIndex);
        matchIndexByFollower.put(member, 0L);
      }
    }
    matchIndexByFollower.put(nodeId, logStore.lastIndex());
  }

  private void ensureLeader() {
    if (role != RaftRole.LEADER) {
      throw new IllegalStateException("Operation requires the leader role");
    }
  }

  private void stepDown(long newTerm, NodeId newLeaderId) {
    currentTerm = newTerm;
    role = RaftRole.FOLLOWER;
    votedFor = null;
    leaderId = newLeaderId;
    termStore.persistTerm(currentTerm, null);
    resetElectionDeadline();
  }

  private void resetElectionDeadline() {
    int rangeMillis =
        (int) Math.max(1L, configuration.maxElectionTimeout().toMillis() - configuration.minElectionTimeout().toMillis() + 1L);
    long timeoutMillis =
        configuration.minElectionTimeout().toMillis() + randomSource.nextInt(rangeMillis);
    electionDeadlineNanos = logicalClockNanos + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
  }

  private void restorePersistentState() {
    TermState persisted = termStore.load();
    currentTerm = persisted.currentTerm();
    votedFor = persisted.votedFor();
    commitIndex = persisted.commitIndex();
    lastAppliedIndex = persisted.lastAppliedIndex();
    snapshotStore.loadLatest()
        .ifPresent(
            snapshot -> {
              stateMachine.installSnapshot(snapshot.descriptor(), snapshot.snapshotBytes());
              logStore.installSnapshotBoundary(
                  snapshot.descriptor().lastIncludedIndex(), snapshot.descriptor().lastIncludedTerm());
              membership = snapshot.descriptor().membership();
              commitIndex = Math.max(commitIndex, snapshot.descriptor().lastIncludedIndex());
              lastAppliedIndex = Math.max(lastAppliedIndex, snapshot.descriptor().lastIncludedIndex());
            });
  }

  private static final class SnapshotInstallBuffer {

    private final SnapshotDescriptor descriptor;
    private final java.io.ByteArrayOutputStream byteStream = new java.io.ByteArrayOutputStream();

    private SnapshotInstallBuffer(SnapshotDescriptor descriptor) {
      this.descriptor = descriptor;
    }

    private void append(long offset, byte[] bytes) {
      if (offset != byteStream.size()) {
        throw new IllegalArgumentException("Snapshot chunks must arrive in order");
      }
      byteStream.writeBytes(bytes);
    }

    private byte[] bytes() {
      return byteStream.toByteArray();
    }
  }
}
