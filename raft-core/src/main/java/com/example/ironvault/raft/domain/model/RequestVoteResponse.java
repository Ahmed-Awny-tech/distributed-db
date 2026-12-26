package com.example.ironvault.raft.domain.model;

/**
 * RequestVote RPC response.
 *
 * @param responderId responding node
 * @param term responder term
 * @param voteGranted whether the vote was granted
 */
public record RequestVoteResponse(NodeId responderId, long term, boolean voteGranted) {}

