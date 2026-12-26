package com.example.ironvault.raft.domain.model;

/**
 * InstallSnapshot RPC response.
 *
 * @param responderId responding follower
 * @param term follower term
 * @param accepted whether the chunk was accepted
 * @param lastAppliedIndex follower snapshot installation progress
 */
public record InstallSnapshotResponse(
    NodeId responderId, long term, boolean accepted, long lastAppliedIndex) {}

