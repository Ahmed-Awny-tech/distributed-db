package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.api.StorageEngineConfig;
import com.example.ironvault.storage.domain.model.SSTableMetadata;
import com.example.ironvault.storage.domain.model.ValueRecord;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.util.List;

/**
 * Writes immutable SSTables with an embedded sparse index, bloom filter, and footer.
 */
public final class SSTableWriter {

  static final int HEADER_SIZE = Integer.BYTES * 4;
  private static final int FOOTER_SIZE = Integer.BYTES * 4 + Long.BYTES * 3 + Integer.BYTES * 3;
  private static final int MAGIC = 0x49565354;
  private static final int VERSION = 1;

  private final StorageEngineConfig config;
  private final Clock clock;

  /**
   * Creates a writer.
   *
   * @param config engine configuration
   */
  public SSTableWriter(StorageEngineConfig config) {
    this(config, Clock.systemUTC());
  }

  SSTableWriter(StorageEngineConfig config, Clock clock) {
    this.config = config;
    this.clock = clock;
  }

  /**
   * Persists sorted records into a new SSTable.
   *
   * @param level target level
   * @param tableId table identifier
   * @param records sorted records
   * @return persisted SSTable metadata
   * @throws IOException when writing fails
   */
  public SSTableMetadata write(int level, long tableId, List<ValueRecord> records) throws IOException {
    if (records.isEmpty()) {
      throw new IllegalArgumentException("Cannot write an empty SSTable");
    }
    Path levelDirectory = config.dataDirectory().resolve("sstables").resolve("level-" + level);
    Files.createDirectories(levelDirectory);
    Path tempPath = levelDirectory.resolve("L" + level + "-T" + tableId + ".sst.tmp");
    Path finalPath = levelDirectory.resolve("L" + level + "-T" + tableId + ".sst");

    List<SparseIndex.IndexEntry> indexEntries = SparseIndex.mutableEntries();
    PersistentBloomFilter bloomFilter =
        new PersistentBloomFilter(records.size(), config.bloomFilterBitsPerKey());

    byte[] minKey = records.get(0).unsafeKeyView();
    byte[] maxKey = records.get(records.size() - 1).unsafeKeyView();
    long minSequence = Long.MAX_VALUE;
    long maxSequence = Long.MIN_VALUE;
    long entryCount = 0L;
    long offset = HEADER_SIZE;

    try (FileChannel channel =
        FileChannel.open(
            tempPath,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE)) {
      writeHeader(channel, level);
      for (ValueRecord record : records) {
        if (entryCount % config.sparseIndexInterval() == 0) {
          indexEntries.add(new SparseIndex.IndexEntry(record.unsafeKeyView(), offset));
        }
        bloomFilter.add(record.unsafeKeyView());
        writeRecord(channel, record);
        offset += record.serializedSizeBytes();
        entryCount++;
        minSequence = Math.min(minSequence, record.sequenceNumber());
        maxSequence = Math.max(maxSequence, record.sequenceNumber());
      }

      byte[] metadataBlock =
          serializeMetadata(entryCount, minSequence, maxSequence, minKey, maxKey, tableId, level);
      byte[] indexBlock = serializeIndex(indexEntries);
      byte[] bloomBlock = bloomFilter.toBytes();

      long metadataOffset = offset;
      writeFully(channel, ByteBuffer.wrap(metadataBlock));
      long indexOffset = metadataOffset + metadataBlock.length;
      writeFully(channel, ByteBuffer.wrap(indexBlock));
      long bloomOffset = indexOffset + indexBlock.length;
      writeFully(channel, ByteBuffer.wrap(bloomBlock));
      writeFooter(channel, metadataOffset, metadataBlock.length, indexOffset, indexBlock.length, bloomOffset, bloomBlock.length);
      channel.force(true);
    }

    Files.move(tempPath, finalPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    return new SSTableMetadata(
        tableId,
        level,
        finalPath,
        minKey,
        maxKey,
        entryCount,
        minSequence,
        maxSequence,
        clock.millis());
  }

  static byte[] serializeMetadata(
      long entryCount,
      long minSequence,
      long maxSequence,
      byte[] minKey,
      byte[] maxKey,
      long tableId,
      int level)
      throws IOException {
    try (ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(byteStream)) {
      output.writeLong(entryCount);
      output.writeLong(minSequence);
      output.writeLong(maxSequence);
      output.writeLong(tableId);
      output.writeInt(level);
      output.writeInt(minKey.length);
      output.write(minKey);
      output.writeInt(maxKey.length);
      output.write(maxKey);
      output.flush();
      return byteStream.toByteArray();
    }
  }

  static byte[] serializeIndex(List<SparseIndex.IndexEntry> indexEntries) throws IOException {
    try (ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(byteStream)) {
      output.writeInt(indexEntries.size());
      for (SparseIndex.IndexEntry entry : indexEntries) {
        output.writeInt(entry.key().length);
        output.write(entry.key());
        output.writeLong(entry.offset());
      }
      output.flush();
      return byteStream.toByteArray();
    }
  }

  private static void writeHeader(FileChannel channel, int level) throws IOException {
    ByteBuffer buffer = ByteBuffer.allocateDirect(HEADER_SIZE);
    buffer.putInt(MAGIC);
    buffer.putInt(VERSION);
    buffer.putInt(level);
    buffer.putInt(0);
    buffer.flip();
    writeFully(channel, buffer);
  }

  private static void writeFooter(
      FileChannel channel,
      long metadataOffset,
      int metadataLength,
      long indexOffset,
      int indexLength,
      long bloomOffset,
      int bloomLength)
      throws IOException {
    ByteBuffer buffer = ByteBuffer.allocateDirect(FOOTER_SIZE);
    buffer.putInt(MAGIC);
    buffer.putInt(VERSION);
    buffer.putLong(metadataOffset);
    buffer.putInt(metadataLength);
    buffer.putLong(indexOffset);
    buffer.putInt(indexLength);
    buffer.putLong(bloomOffset);
    buffer.putInt(bloomLength);
    buffer.putInt(0);
    buffer.putInt(0);
    buffer.flip();
    writeFully(channel, buffer);
  }

  private static void writeRecord(FileChannel channel, ValueRecord record) throws IOException {
    byte[] key = record.unsafeKeyView();
    byte[] value = record.unsafeValueView();
    ByteBuffer buffer = ByteBuffer.allocateDirect(record.serializedSizeBytes());
    buffer.putInt(key.length);
    buffer.putInt(value == null ? -1 : value.length);
    buffer.putLong(record.sequenceNumber());
    buffer.put(key);
    if (value != null) {
      buffer.put(value);
    }
    buffer.flip();
    writeFully(channel, buffer);
  }

  static int footerSize() {
    return FOOTER_SIZE;
  }

  static int magic() {
    return MAGIC;
  }

  static int version() {
    return VERSION;
  }

  static void writeFully(FileChannel channel, ByteBuffer buffer) throws IOException {
    while (buffer.hasRemaining()) {
      channel.write(buffer);
    }
  }
}
