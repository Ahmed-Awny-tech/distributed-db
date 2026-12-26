package com.example.ironvault.raft.domain.port;

/**
 * Randomness abstraction used for deterministic election-timeout tests.
 */
public interface RandomSource {

  /**
   * Returns a pseudo-random integer from zero inclusive to the supplied bound exclusive.
   *
   * @param bound exclusive upper bound
   * @return pseudo-random value
   */
  int nextInt(int bound);
}

