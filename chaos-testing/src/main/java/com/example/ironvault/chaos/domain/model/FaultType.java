package com.example.ironvault.chaos.domain.model;

/** Supported fault-injection types for the cluster simulator. */
public enum FaultType {
  RANDOM_NODE_TERMINATION,
  NETWORK_PARTITION,
  PACKET_DROP,
  MESSAGE_DELAY,
  DISK_STALL
}

