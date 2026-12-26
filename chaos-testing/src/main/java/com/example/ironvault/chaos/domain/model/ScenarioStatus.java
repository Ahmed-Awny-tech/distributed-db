package com.example.ironvault.chaos.domain.model;

/** Runtime state of a chaos scenario. */
public enum ScenarioStatus {
  CREATED,
  RUNNING,
  HEALING,
  VALIDATING,
  COMPLETED,
  FAILED,
  CANCELLED
}

