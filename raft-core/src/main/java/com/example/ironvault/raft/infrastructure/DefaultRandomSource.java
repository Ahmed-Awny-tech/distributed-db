package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.domain.port.RandomSource;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Production random source backed by {@link ThreadLocalRandom}.
 */
public final class DefaultRandomSource implements RandomSource {

  @Override
  public int nextInt(int bound) {
    return ThreadLocalRandom.current().nextInt(bound);
  }
}

