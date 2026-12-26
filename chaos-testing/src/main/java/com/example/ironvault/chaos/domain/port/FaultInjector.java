package com.example.ironvault.chaos.domain.port;

import com.example.ironvault.chaos.domain.model.FaultAction;

/**
 * Injects and heals low-level simulator faults.
 */
public interface FaultInjector {

  /**
   * Injects a fault action.
   *
   * @param action fault action
   */
  void inject(FaultAction action);

  /**
   * Heals a previously injected action.
   *
   * @param action fault action
   */
  void heal(FaultAction action);
}

