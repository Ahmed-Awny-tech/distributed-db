package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.api.StorageEngineConfig;
import com.example.ironvault.storage.domain.model.SSTableMetadata;
import com.example.ironvault.storage.domain.model.ValueRecord;
import com.example.ironvault.storage.domain.service.CompactionPlanner;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Executes levelled compaction plans synchronously.
 */
public final class LevelledCompactor {

  private final StorageEngineConfig config;
  private final CompactionPlanner planner;
  private final AtomicLong nextTableId;

  /**
   * Creates a compactor.
   *
   * @param config engine configuration
   * @param planner compaction planner
   * @param nextTableId shared table-id generator
   */
  public LevelledCompactor(
      StorageEngineConfig config, CompactionPlanner planner, AtomicLong nextTableId) {
    this.config = config;
    this.planner = planner;
    this.nextTableId = nextTableId;
  }

  /**
   * Runs compaction until no more plans are available.
   *
   * @param tablesByLevel mutable table registry
   * @return whether any compaction ran
   * @throws IOException when compaction fails
   */
  public boolean compact(Map<Integer, List<SSTableReader>> tablesByLevel) throws IOException {
    boolean compacted = false;
    while (true) {
      Optional<CompactionPlanner.CompactionPlan> plan = planner.plan(toMetadataLevels(tablesByLevel));
      if (plan.isEmpty()) {
        return compacted;
      }
      execute(plan.orElseThrow(), tablesByLevel);
      compacted = true;
    }
  }

  private void execute(
      CompactionPlanner.CompactionPlan plan, Map<Integer, List<SSTableReader>> tablesByLevel)
      throws IOException {
    List<SSTableReader> inputs = resolveInputs(plan.inputs(), tablesByLevel);
    TreeMap<ByteArrayWrapper, ValueRecord> merged = new TreeMap<>();
    for (SSTableReader reader : inputs) {
      for (ValueRecord record : reader.readAll()) {
        ByteArrayWrapper key = ByteArrayWrapper.wrapUnsafe(record.unsafeKeyView());
        ValueRecord existing = merged.get(key);
        if (existing == null || record.sequenceNumber() > existing.sequenceNumber()) {
          merged.put(key, record);
        }
      }
    }

    List<ValueRecord> outputRecords = new ArrayList<>();
    boolean bottomLevel = plan.targetLevel() == config.maxLevels() - 1;
    for (ValueRecord record : merged.values()) {
      if (bottomLevel && config.dropTombstonesAtBottomLevel() && record.deleted()) {
        continue;
      }
      outputRecords.add(record);
    }

    if (!outputRecords.isEmpty()) {
      SSTableWriter writer = new SSTableWriter(config);
      SSTableMetadata metadata =
          writer.write(plan.targetLevel(), nextTableId.getAndIncrement(), outputRecords);
      SSTableReader outputReader = SSTableReader.open(metadata.filePath());
      tablesByLevel.computeIfAbsent(plan.targetLevel(), ignored -> new ArrayList<>()).add(outputReader);
      sortLevel(tablesByLevel.get(plan.targetLevel()), plan.targetLevel());
    }

    for (SSTableReader input : inputs) {
      List<SSTableReader> levelReaders = tablesByLevel.get(input.metadata().level());
      if (levelReaders != null) {
        levelReaders.remove(input);
      }
      input.close();
      Files.deleteIfExists(input.metadata().filePath());
    }
  }

  private List<List<SSTableMetadata>> toMetadataLevels(Map<Integer, List<SSTableReader>> tablesByLevel) {
    List<List<SSTableMetadata>> levels = new ArrayList<>(config.maxLevels());
    for (int level = 0; level < config.maxLevels(); level++) {
      List<SSTableMetadata> metadata = new ArrayList<>();
      for (SSTableReader reader : tablesByLevel.getOrDefault(level, List.of())) {
        metadata.add(reader.metadata());
      }
      levels.add(List.copyOf(metadata));
    }
    return levels;
  }

  private List<SSTableReader> resolveInputs(
      List<SSTableMetadata> metadata, Map<Integer, List<SSTableReader>> tablesByLevel) {
    List<SSTableReader> resolved = new ArrayList<>();
    for (SSTableMetadata table : metadata) {
      for (SSTableReader reader : tablesByLevel.getOrDefault(table.level(), List.of())) {
        if (reader.metadata().tableId() == table.tableId()) {
          resolved.add(reader);
          break;
        }
      }
    }
    return resolved;
  }

  static void sortLevel(List<SSTableReader> readers, int level) {
    if (level == 0) {
      readers.sort(Comparator.comparingLong((SSTableReader reader) -> reader.metadata().maxSequenceNumber()).reversed());
      return;
    }
    readers.sort((left, right) -> ByteArrayWrapper.compare(left.metadata().minKey(), right.metadata().minKey()));
  }
}
