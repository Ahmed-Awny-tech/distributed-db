package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.domain.port.RandomSource;
import java.util.ArrayDeque;
import java.util.Queue;

final class TestRandomSource implements RandomSource {

  private final Queue<Integer> values = new ArrayDeque<>();

  TestRandomSource(int... values) {
    for (int value : values) {
      this.values.add(value);
    }
  }

  @Override
  public int nextInt(int bound) {
    Integer value = values.poll();
    if (value == null) {
      return 0;
    }
    return Math.floorMod(value, bound);
  }
}

