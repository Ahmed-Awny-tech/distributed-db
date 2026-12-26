package com.example.ironvault.raft.domain.model;

/**
 * AppendEntries RPC response.
 *
 * @param responderId responding node
 * @param term responder term
 * @param success whether the append succeeded
 * @param matchIndex highest replicated index on the follower
 * @param rejectHintIndex optional conflict hint used to accelerate backtracking
 */
public record AppendEntriesResponse(
    NodeId responderId, long term, boolean success, long matchIndex, long rejectHintIndex) {}

