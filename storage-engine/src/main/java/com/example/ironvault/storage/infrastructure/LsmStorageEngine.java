package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.api.StorageEngineConfig;
import com.example.ironvault.storage.application.StorageEngineFacade;
import com.example.ironvault.storage.domain.model.SSTableMetadata;
import com.example.ironvault.storage.domain.model.ValueRecord;
import com.example.ironvault.storage.domain.model.WriteBatch;
import com.example.ironvault.storage.domain.service.RecoveryManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe LSM storage engine with WAL-backed writes and synchronous compaction.
 */
public final class LsmStorageEngine implements RecoveryManager, StorageEngineFacade, AutoCloseable {

  private final StorageEngineConfig config;
  private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
  private final ConcurrentMemtable memtable = new ConcurrentMemtable();
  private final Map<Integer, List<SSTableReader>> tablesByLevel = new java.util.HashMap<>();
  private final AtomicLong nextSequenceNumber = new AtomicLong(1L);
  private final AtomicLong nextTableId = new AtomicLong(1L);
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
  private final FileWriteAheadLog wal;
  private final LevelledCompactor compactor;

  private LsmStorageEngine(StorageEngineConfig config, FileWriteAheadLog wal) {
    this.config = config;
    this.wal = wal;
    this.compactor =
        new LevelledCompactor(config, new LevelledCompactionPlanner(config), nextTableId);
  }

  /**
   * Opens a storage engine.
   *
   * @param config engine configuration
   * @return opened engine
   * @throws IOException when initialization fails
   */
  public static LsmStorageEngine open(StorageEngineConfig config) throws IOException {
    Files.createDirectories(config.dataDirectory());
    FileWriteAheadLog wal = new FileWriteAheadLog(config.dataDirectory().resolve("wal").resolve("active.wal"));
    LsmStorageEngine engine = new LsmStorageEngine(config, wal);
    engine.recoverSynchronously();
    return engine;
  }

  /**
   * Asynchronously writes a value.
   *
   * @param key binary key
   * @param value binary value
   * @return completion future
   */
  public CompletableFuture<Void> put(byte[] key, byte[] value) {
    return CompletableFuture.runAsync(
        () -> {
          try {
            applySynchronously(WriteBatch.builder().put(key, value).build());
          } catch (IOException exception) {
            throw new StorageException("Failed to put key", exception);
          }
        },
        executor);
  }

  /**
   * Asynchronously reads a value.
   *
   * @param key binary key
   * @return completion future containing the latest live record
   */
  public CompletableFuture<Optional<ValueRecord>> get(byte[] key) {
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            return getSynchronously(key);
          } catch (IOException exception) {
            throw new StorageException("Failed to get key", exception);
          }
        },
        executor);
  }

  /**
   * Asynchronously deletes a value.
   *
   * @param key binary key
   * @return completion future
   */
  public CompletableFuture<Void> delete(byte[] key) {
    return CompletableFuture.runAsync(
        () -> {
          try {
            applySynchronously(WriteBatch.builder().delete(key).build());
          } catch (IOException exception) {
            throw new StorageException("Failed to delete key", exception);
          }
        },
        executor);
  }

  @Override
  public CompletableFuture<Void> apply(WriteBatch writeBatch) {
    return CompletableFuture.runAsync(
        () -> {
          try {
            applySynchronously(writeBatch);
          } catch (IOException exception) {
            throw new StorageException("Failed to apply write batch", exception);
          }
        },
        executor);
  }

  @Override
  public CompletableFuture<Void> flushMemtable() {
    return CompletableFuture.runAsync(
        () -> {
          try {
            flushMemtableSynchronously();
          } catch (IOException exception) {
            throw new StorageException("Failed to flush memtable", exception);
          }
        },
        executor);
  }

  @Override
  public CompletableFuture<Void> recover() {
    return CompletableFuture.runAsync(
        () -> {
          try {
            recoverSynchronously();
          } catch (IOException exception) {
            throw new StorageException("Failed to recover storage engine", exception);
          }
        },
        executor);
  }

  @Override
  public CompletableFuture<Void> compact() {
    return CompletableFuture.runAsync(
        () -> {
          try {
            compactSynchronously();
          } catch (IOException exception) {
            throw new StorageException("Failed to compact storage engine", exception);
          }
        },
        executor);
  }

  /**
   * Returns a consistent view of current SSTable metadata.
   *
   * @return immutable metadata snapshot
   */
  public List<SSTableMetadata> sstables() {
    lock.readLock().lock();
    try {
      List<SSTableMetadata> tables = new ArrayList<>();
      for (List<SSTableReader> readers : tablesByLevel.values()) {
        for (SSTableReader reader : readers) {
          tables.add(reader.metadata());
        }
      }
      return List.copyOf(tables);
    } finally {
      lock.readLock().unlock();
    }
  }

  @Override
  public void close() throws Exception {
    lock.writeLock().lock();
    try {
      wal.close();
      for (List<SSTableReader> readers : tablesByLevel.values()) {
        for (SSTableReader reader : readers) {
          reader.close();
        }
      }
      tablesByLevel.clear();
      executor.shutdown();
    } finally {
      lock.writeLock().unlock();
    }
  }

  private void applySynchronously(WriteBatch batch) throws IOException {
    lock.writeLock().lock();
    try {
      List<ValueRecord> records = new ArrayList<>(batch.mutations().size());
      for (WriteBatch.Mutation mutation : batch.mutations()) {
        long sequence = nextSequenceNumber.getAndIncrement();
        if (mutation.type() == WriteBatch.Type.PUT) {
          records.add(ValueRecord.live(mutation.key(), mutation.value(), sequence));
        } else {
          records.add(ValueRecord.tombstone(mutation.key(), sequence));
        }
      }
      wal.append(records);
      for (ValueRecord record : records) {
        memtable.put(record);
      }
      if (memtable.approximateSizeBytes() >= config.memtableFlushThresholdBytes()) {
        flushMemtableInternal();
      }
    } finally {
      lock.writeLock().unlock();
    }
  }

  private Optional<ValueRecord> getSynchronously(byte[] key) throws IOException {
    lock.readLock().lock();
    try {
      Optional<ValueRecord> fromMemtable = memtable.get(key);
      if (fromMemtable.isPresent()) {
        return fromMemtable.filter(record -> !record.deleted());
      }
      for (int level = 0; level < config.maxLevels(); level++) {
        for (SSTableReader reader : tablesByLevel.getOrDefault(level, List.of())) {
          Optional<ValueRecord> candidate = reader.get(key);
          if (candidate.isPresent()) {
            return candidate.filter(record -> !record.deleted());
          }
        }
      }
      return Optional.empty();
    } finally {
      lock.readLock().unlock();
    }
  }

  private void flushMemtableSynchronously() throws IOException {
    lock.writeLock().lock();
    try {
      flushMemtableInternal();
    } finally {
      lock.writeLock().unlock();
    }
  }

  private void flushMemtableInternal() throws IOException {
    if (memtable.isEmpty()) {
      return;
    }
    List<ValueRecord> snapshot = memtable.snapshot();
    SSTableWriter writer = new SSTableWriter(config);
    SSTableMetadata metadata = writer.write(0, nextTableId.getAndIncrement(), snapshot);
    SSTableReader reader = SSTableReader.open(metadata.filePath());
    tablesByLevel.computeIfAbsent(0, ignored -> new ArrayList<>()).add(reader);
    LevelledCompactor.sortLevel(tablesByLevel.get(0), 0);
    memtable.clear();
    wal.reset();
    compactor.compact(tablesByLevel);
  }

  private void recoverSynchronously() throws IOException {
    lock.writeLock().lock();
    try {
      memtable.clear();
      closeReaders();
      tablesByLevel.clear();
      long highestTableId = loadSstables();
      long highestSequence = 0L;
      for (ValueRecord record : wal.recover()) {
        memtable.put(record);
        highestSequence = Math.max(highestSequence, record.sequenceNumber());
      }
      highestSequence = Math.max(highestSequence, highestSequenceAcrossSstables());
      nextSequenceNumber.set(highestSequence + 1L);
      nextTableId.set(highestTableId + 1L);
    } finally {
      lock.writeLock().unlock();
    }
  }

  private void compactSynchronously() throws IOException {
    lock.writeLock().lock();
    try {
      compactor.compact(tablesByLevel);
    } finally {
      lock.writeLock().unlock();
    }
  }

  private long loadSstables() throws IOException {
    Path root = config.dataDirectory().resolve("sstables");
    if (!Files.exists(root)) {
      return 0L;
    }
    long highestTableId = 0L;
    for (int level = 0; level < config.maxLevels(); level++) {
      Path levelDirectory = root.resolve("level-" + level);
      if (!Files.isDirectory(levelDirectory)) {
        continue;
      }
      List<SSTableReader> readers = new ArrayList<>();
      try (java.util.stream.Stream<Path> stream = Files.list(levelDirectory)) {
        for (Path path : stream.filter(candidate -> candidate.getFileName().toString().endsWith(".sst")).toList()) {
          SSTableReader reader = SSTableReader.open(path);
          readers.add(reader);
          highestTableId = Math.max(highestTableId, reader.metadata().tableId());
        }
      }
      LevelledCompactor.sortLevel(readers, level);
      tablesByLevel.put(level, readers);
    }
    return highestTableId;
  }

  private long highestSequenceAcrossSstables() {
    long highest = 0L;
    for (List<SSTableReader> readers : tablesByLevel.values()) {
      for (SSTableReader reader : readers) {
        highest = Math.max(highest, reader.metadata().maxSequenceNumber());
      }
    }
    return highest;
  }

  private void closeReaders() throws IOException {
    for (List<SSTableReader> readers : tablesByLevel.values()) {
      for (SSTableReader reader : readers) {
        reader.close();
      }
    }
  }
}
