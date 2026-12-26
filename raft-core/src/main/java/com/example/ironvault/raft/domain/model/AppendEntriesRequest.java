package com.example.ironvault.raft.domain.model;

import java.util.List;

/**
 * AppendEntries RPC request.
 *
 * @param leaderId current leader
 * @param term leader term
 * @param prevLogIndex index immediately preceding the entries
 * @param prevLogTerm term of {@code prevLogIndex}
 * @param entries log entries to append
 * @param leaderCommitIndex leader commit index
 */
public record AppendEntriesRequest(
    NodeId leaderId,
    long term,
    long prevLogIndex,
    long prevLogTerm,
    List<LogEntry> entries,
    long leaderCommitIndex) {

  public AppendEntriesRequest {
    entries = List.copyOf(entries);
  }
}

