package com.example.ironvault.raft.domain.model;

/** Current role of a Raft node. */
public enum RaftRole {
  FOLLOWER,
  CANDIDATE,
  LEADER
}

