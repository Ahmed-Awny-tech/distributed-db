package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.TermState;
import com.example.ironvault.raft.domain.port.PersistentTermStore;

/**
 * Thread-safe in-memory term store used by tests and examples.
 */
public final class InMemoryPersistentTermStore implements PersistentTermStore {

  private volatile TermState state = TermState.initial();

  @Override
  public synchronized TermState load() {
    return state;
  }

  @Override
  public synchronized void persistTerm(long currentTerm, NodeId votedFor) {
    state = new TermState(currentTerm, votedFor, state.commitIndex(), state.lastAppliedIndex());
  }

  @Override
  public synchronized void persistCommitIndex(long commitIndex) {
    state = new TermState(state.currentTerm(), state.votedFor(), commitIndex, state.lastAppliedIndex());
  }

  @Override
  public synchronized void persistLastApplied(long lastAppliedIndex) {
    state = new TermState(state.currentTerm(), state.votedFor(), state.commitIndex(), lastAppliedIndex);
  }
}

