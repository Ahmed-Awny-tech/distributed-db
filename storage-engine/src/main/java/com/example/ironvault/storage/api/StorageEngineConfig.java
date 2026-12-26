package com.example.ironvault.storage.api;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Runtime configuration for the IronVault storage engine.
 *
 * <p>The defaults are conservative and optimized for local correctness-focused development.
 */
public final class StorageEngineConfig {

  private final Path dataDirectory;
  private final long memtableFlushThresholdBytes;
  private final int sparseIndexInterval;
  private final int bloomFilterBitsPerKey;
  private final int maxLevelZeroSstables;
  private final int maxLevels;
  private final boolean dropTombstonesAtBottomLevel;

  private StorageEngineConfig(Builder builder) {
    this.dataDirectory = Objects.requireNonNull(builder.dataDirectory, "dataDirectory");
    this.memtableFlushThresholdBytes = builder.memtableFlushThresholdBytes;
    this.sparseIndexInterval = builder.sparseIndexInterval;
    this.bloomFilterBitsPerKey = builder.bloomFilterBitsPerKey;
    this.maxLevelZeroSstables = builder.maxLevelZeroSstables;
    this.maxLevels = builder.maxLevels;
    this.dropTombstonesAtBottomLevel = builder.dropTombstonesAtBottomLevel;
  }

  /**
   * Starts building a configuration.
   *
   * @param dataDirectory storage root directory
   * @return mutable builder
   */
  public static Builder builder(Path dataDirectory) {
    return new Builder(dataDirectory);
  }

  /**
   * Returns the storage root directory.
   *
   * @return data directory
   */
  public Path dataDirectory() {
    return dataDirectory;
  }

  /**
   * Returns the approximate memtable threshold that triggers a flush.
   *
   * @return memtable threshold in bytes
   */
  public long memtableFlushThresholdBytes() {
    return memtableFlushThresholdBytes;
  }

  /**
   * Returns the number of entries between sparse-index checkpoints.
   *
   * @return sparse index interval
   */
  public int sparseIndexInterval() {
    return sparseIndexInterval;
  }

  /**
   * Returns the bloom-filter density.
   *
   * @return bits per key
   */
  public int bloomFilterBitsPerKey() {
    return bloomFilterBitsPerKey;
  }

  /**
   * Returns the maximum number of level-0 tables before compaction is required.
   *
   * @return level-0 threshold
   */
  public int maxLevelZeroSstables() {
    return maxLevelZeroSstables;
  }

  /**
   * Returns the number of LSM levels tracked by the engine.
   *
   * @return max levels
   */
  public int maxLevels() {
    return maxLevels;
  }

  /**
   * Returns whether tombstones may be dropped at the bottom-most level.
   *
   * @return {@code true} when bottom-level tombstones can be purged during compaction
   */
  public boolean dropTombstonesAtBottomLevel() {
    return dropTombstonesAtBottomLevel;
  }

  /**
   * Returns the maximum SSTable count for a given level.
   *
   * @param level zero-based level
   * @return level threshold
   */
  public int maxSstablesForLevel(int level) {
    if (level == 0) {
      return maxLevelZeroSstables;
    }
    return maxLevelZeroSstables * (1 << Math.min(level, 8));
  }

  /**
   * Builder for {@link StorageEngineConfig}.
   */
  public static final class Builder {

    private final Path dataDirectory;
    private long memtableFlushThresholdBytes = 4L * 1024L * 1024L;
    private int sparseIndexInterval = 16;
    private int bloomFilterBitsPerKey = 10;
    private int maxLevelZeroSstables = 4;
    private int maxLevels = 4;
    private boolean dropTombstonesAtBottomLevel = true;

    private Builder(Path dataDirectory) {
      this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
    }

    /**
     * Sets the memtable flush threshold.
     *
     * @param bytes threshold in bytes
     * @return this builder
     */
    public Builder memtableFlushThresholdBytes(long bytes) {
      if (bytes <= 0) {
        throw new IllegalArgumentException("memtableFlushThresholdBytes must be positive");
      }
      this.memtableFlushThresholdBytes = bytes;
      return this;
    }

    /**
     * Sets the sparse-index interval.
     *
     * @param entries interval in entries
     * @return this builder
     */
    public Builder sparseIndexInterval(int entries) {
      if (entries <= 0) {
        throw new IllegalArgumentException("sparseIndexInterval must be positive");
      }
      this.sparseIndexInterval = entries;
      return this;
    }

    /**
     * Sets bloom-filter density.
     *
     * @param bitsPerKey bits per key
     * @return this builder
     */
    public Builder bloomFilterBitsPerKey(int bitsPerKey) {
      if (bitsPerKey <= 0) {
        throw new IllegalArgumentException("bloomFilterBitsPerKey must be positive");
      }
      this.bloomFilterBitsPerKey = bitsPerKey;
      return this;
    }

    /**
     * Sets the level-0 compaction threshold.
     *
     * @param maxSstables level-0 table threshold
     * @return this builder
     */
    public Builder maxLevelZeroSstables(int maxSstables) {
      if (maxSstables <= 1) {
        throw new IllegalArgumentException("maxLevelZeroSstables must be greater than one");
      }
      this.maxLevelZeroSstables = maxSstables;
      return this;
    }

    /**
     * Sets the number of levels in the LSM hierarchy.
     *
     * @param maxLevels number of levels
     * @return this builder
     */
    public Builder maxLevels(int maxLevels) {
      if (maxLevels < 2) {
        throw new IllegalArgumentException("maxLevels must be at least two");
      }
      this.maxLevels = maxLevels;
      return this;
    }

    /**
     * Controls whether bottom-level tombstones may be dropped.
     *
     * @param enabled tombstone purge flag
     * @return this builder
     */
    public Builder dropTombstonesAtBottomLevel(boolean enabled) {
      this.dropTombstonesAtBottomLevel = enabled;
      return this;
    }

    /**
     * Builds the final configuration.
     *
     * @return immutable config
     */
    public StorageEngineConfig build() {
      return new StorageEngineConfig(this);
    }
  }
}
