package com.example.ironvault.networking.domain.model;

import com.example.ironvault.raft.domain.model.NodeId;
import java.util.Objects;

/**
 * Addressable Raft peer reachable over gRPC.
 *
 * @param nodeId Raft node id
 * @param host peer hostname or IP
 * @param port peer gRPC port
 */
public record RpcPeer(NodeId nodeId, String host, int port) {

  /**
   * Creates an addressable peer.
   *
   * @param nodeId Raft node id
   * @param host host name or IP
   * @param port gRPC port
   */
  public RpcPeer {
    nodeId = Objects.requireNonNull(nodeId, "nodeId");
    host = Objects.requireNonNull(host, "host");
    if (host.isBlank()) {
      throw new IllegalArgumentException("host must not be blank");
    }
    if (port <= 0 || port > 65535) {
      throw new IllegalArgumentException("port must be between 1 and 65535");
    }
  }

  /**
   * Returns the gRPC authority string.
   *
   * @return host:port authority
   */
  public String authority() {
    return host + ":" + port;
  }
}

