package com.example.ironvault.raft.domain.model;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;

/**
 * Membership transition replicated through the Raft log.
 *
 * @param type membership operation
 * @param targetId target node id
 */
public record MembershipChange(Type type, NodeId targetId) {

  /**
   * Encodes the membership change as bytes suitable for the Raft log.
   *
   * @return encoded payload
   */
  public byte[] encode() {
    return (type.name() + ":" + targetId.value()).getBytes(StandardCharsets.UTF_8);
  }

  /**
   * Decodes a membership change from bytes.
   *
   * @param payload encoded payload
   * @return decoded membership change
   */
  public static MembershipChange decode(byte[] payload) {
    String value = new String(payload, StandardCharsets.UTF_8);
    String[] parts = value.split(":", 2);
    if (parts.length != 2) {
      throw new IllegalArgumentException("Invalid membership payload");
    }
    return new MembershipChange(Type.valueOf(parts[0]), new NodeId(parts[1]));
  }

  /**
   * Applies the membership change.
   *
   * @param current current membership
   * @return updated membership
   */
  public ClusterMembership applyTo(ClusterMembership current) {
    return switch (type) {
      case ADD_VOTER -> current.withVotingMember(targetId);
      case ADD_LEARNER -> current.withLearner(targetId);
      case PROMOTE_LEARNER -> current.withVotingMember(targetId);
      case REMOVE_MEMBER -> current.without(targetId);
    };
  }

  /** Membership change type. */
  public enum Type {
    ADD_VOTER,
    ADD_LEARNER,
    PROMOTE_LEARNER,
    REMOVE_MEMBER
  }
}

