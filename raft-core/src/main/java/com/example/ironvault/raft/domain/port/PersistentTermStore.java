package com.example.ironvault.raft.domain.port;

import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.TermState;

/**
 * Persistent term and vote storage.
 */
public interface PersistentTermStore {

  /**
   * Loads the latest durable term state.
   *
   * @return durable term state
   */
  TermState load();

  /**
   * Persists a new term/vote pair while preserving commit and applied indexes.
   *
   * @param currentTerm durable term
   * @param votedFor candidate voted for, or {@code null}
   */
  void persistTerm(long currentTerm, NodeId votedFor);

  /**
   * Persists a new commit index.
   *
   * @param commitIndex committed index
   */
  void persistCommitIndex(long commitIndex);

  /**
   * Persists a new applied index.
   *
   * @param lastAppliedIndex last applied index
   */
  void persistLastApplied(long lastAppliedIndex);
}

