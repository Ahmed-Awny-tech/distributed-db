package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.api.StorageEngineConfig;
import com.example.ironvault.storage.domain.model.SSTableMetadata;
import com.example.ironvault.storage.domain.service.CompactionPlanner;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Simple deterministic planner for levelled compaction.
 */
public final class LevelledCompactionPlanner implements CompactionPlanner {

  private final StorageEngineConfig config;

  /**
   * Creates a planner.
   *
   * @param config engine configuration
   */
  public LevelledCompactionPlanner(StorageEngineConfig config) {
    this.config = config;
  }

  @Override
  public Optional<CompactionPlan> plan(List<List<SSTableMetadata>> sstablesByLevel) {
    for (int level = 0; level < Math.min(config.maxLevels() - 1, sstablesByLevel.size() - 1); level++) {
      List<SSTableMetadata> currentLevel = sstablesByLevel.get(level);
      if (currentLevel.size() < config.maxSstablesForLevel(level)) {
        continue;
      }
      List<SSTableMetadata> inputs = new ArrayList<>(currentLevel);
      List<SSTableMetadata> nextLevel = sstablesByLevel.get(level + 1);
      if (!nextLevel.isEmpty()) {
        byte[] minKey = currentLevel.stream().min((left, right) -> ByteArrayWrapper.compare(left.minKey(), right.minKey())).orElseThrow().minKey();
        byte[] maxKey = currentLevel.stream().max((left, right) -> ByteArrayWrapper.compare(left.maxKey(), right.maxKey())).orElseThrow().maxKey();
        for (SSTableMetadata candidate : nextLevel) {
          if (rangesOverlap(minKey, maxKey, candidate.minKey(), candidate.maxKey())) {
            inputs.add(candidate);
          }
        }
      }
      return Optional.of(new CompactionPlan(level, level + 1, List.copyOf(inputs)));
    }
    return Optional.empty();
  }

  private boolean rangesOverlap(byte[] leftMin, byte[] leftMax, byte[] rightMin, byte[] rightMax) {
    return ByteArrayWrapper.compare(leftMin, rightMax) <= 0
        && ByteArrayWrapper.compare(rightMin, leftMax) <= 0;
  }
}
