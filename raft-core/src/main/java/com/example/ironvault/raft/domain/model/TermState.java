package com.example.ironvault.raft.domain.model;

/**
 * Persistent term state.
 *
 * @param currentTerm latest durable term
 * @param votedFor candidate voted for in the term, or {@code null}
 * @param commitIndex durable committed index
 * @param lastAppliedIndex last applied state-machine index
 */
public record TermState(long currentTerm, NodeId votedFor, long commitIndex, long lastAppliedIndex) {

  /**
   * Returns an initial term state.
   *
   * @return zeroed term state
   */
  public static TermState initial() {
    return new TermState(0L, null, 0L, 0L);
  }
}

