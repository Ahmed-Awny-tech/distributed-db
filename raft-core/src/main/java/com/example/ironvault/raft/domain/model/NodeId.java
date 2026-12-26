package com.example.ironvault.raft.domain.model;

import java.util.Objects;

/**
 * Stable identity for a Raft node.
 *
 * @param value external node identifier
 */
public record NodeId(String value) implements Comparable<NodeId> {

  /**
   * Creates a node id.
   *
   * @param value external node identifier
   */
  public NodeId {
    value = Objects.requireNonNull(value, "value");
    if (value.isBlank()) {
      throw new IllegalArgumentException("value must not be blank");
    }
  }

  @Override
  public int compareTo(NodeId other) {
    return value.compareTo(other.value);
  }
}

