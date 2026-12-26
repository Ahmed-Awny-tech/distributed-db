package com.example.ironvault.storage.domain.service;

import com.example.ironvault.storage.domain.model.SSTableMetadata;
import java.util.List;
import java.util.Optional;

/**
 * Chooses when and what to compact across LSM levels.
 */
public interface CompactionPlanner {

  /**
   * Produces the next compaction plan, if any.
   *
   * @param sstablesByLevel immutable level view
   * @return compaction plan or empty when no compaction is required
   */
  Optional<CompactionPlan> plan(List<List<SSTableMetadata>> sstablesByLevel);

  /**
   * Immutable compaction plan.
   *
   * @param sourceLevel source level
   * @param targetLevel target level
   * @param inputs input tables to merge
   */
  record CompactionPlan(int sourceLevel, int targetLevel, List<SSTableMetadata> inputs) {}
}
