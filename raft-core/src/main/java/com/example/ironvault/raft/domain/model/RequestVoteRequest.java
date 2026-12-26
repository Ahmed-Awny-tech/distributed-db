package com.example.ironvault.raft.domain.model;

/**
 * RequestVote RPC request.
 *
 * @param candidateId candidate requesting the vote
 * @param term candidate term
 * @param lastLogIndex candidate last log index
 * @param lastLogTerm candidate last log term
 */
public record RequestVoteRequest(
    NodeId candidateId, long term, long lastLogIndex, long lastLogTerm) {}

