package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.domain.model.SSTableMetadata;
import com.example.ironvault.storage.domain.model.ValueRecord;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reads immutable SSTables from disk using the sparse index and bloom filter to limit IO.
 */
public final class SSTableReader implements AutoCloseable {

  private final FileChannel channel;
  private final SSTableMetadata metadata;
  private final SparseIndex sparseIndex;
  private final PersistentBloomFilter bloomFilter;
  private final long dataEndOffset;

  private SSTableReader(
      FileChannel channel,
      SSTableMetadata metadata,
      SparseIndex sparseIndex,
      PersistentBloomFilter bloomFilter,
      long dataEndOffset) {
    this.channel = channel;
    this.metadata = metadata;
    this.sparseIndex = sparseIndex;
    this.bloomFilter = bloomFilter;
    this.dataEndOffset = dataEndOffset;
  }

  /**
   * Opens an SSTable reader.
   *
   * @param path SSTable path
   * @return opened reader
   * @throws IOException when opening or parsing fails
   */
  public static SSTableReader open(Path path) throws IOException {
    FileChannel channel = FileChannel.open(path, StandardOpenOption.READ);
    long size = channel.size();
    ByteBuffer footer = ByteBuffer.allocateDirect(SSTableWriter.footerSize());
    readExactly(channel, footer, size - SSTableWriter.footerSize());
    footer.flip();
    int magic = footer.getInt();
    int version = footer.getInt();
    if (magic != SSTableWriter.magic() || version != SSTableWriter.version()) {
      throw new IOException("Invalid SSTable footer for " + path);
    }
    long metadataOffset = footer.getLong();
    int metadataLength = footer.getInt();
    long indexOffset = footer.getLong();
    int indexLength = footer.getInt();
    long bloomOffset = footer.getLong();
    int bloomLength = footer.getInt();

    MetadataBlock metadataBlock = readMetadata(channel, metadataOffset, metadataLength, path);
    SparseIndex sparseIndex = readIndex(channel, indexOffset, indexLength);
    PersistentBloomFilter bloomFilter = readBloom(channel, bloomOffset, bloomLength);
    return new SSTableReader(channel, metadataBlock.metadata(), sparseIndex, bloomFilter, metadataOffset);
  }

  /**
   * Returns SSTable metadata.
   *
   * @return immutable metadata
   */
  public SSTableMetadata metadata() {
    return metadata;
  }

  /**
   * Performs a point lookup.
   *
   * @param key binary key
   * @return latest matching record if found
   * @throws IOException when reading fails
   */
  public Optional<ValueRecord> get(byte[] key) throws IOException {
    if (ByteArrayWrapper.compare(key, metadata.minKey()) < 0
        || ByteArrayWrapper.compare(key, metadata.maxKey()) > 0) {
      return Optional.empty();
    }
    if (!bloomFilter.mightContain(key)) {
      return Optional.empty();
    }
    long offset = sparseIndex.floorOffset(key);
    while (offset < dataEndOffset) {
      RecordCursor cursor = readRecord(offset);
      int comparison = ByteArrayWrapper.compare(cursor.record().unsafeKeyView(), key);
      if (comparison == 0) {
        return Optional.of(cursor.record());
      }
      if (comparison > 0) {
        return Optional.empty();
      }
      offset = cursor.nextOffset();
    }
    return Optional.empty();
  }

  /**
   * Reads all records in sorted order. Intended for flush verification and bounded compaction.
   *
   * @return sorted records
   * @throws IOException when reading fails
   */
  public List<ValueRecord> readAll() throws IOException {
    List<ValueRecord> records = new ArrayList<>();
    long offset = SSTableWriter.HEADER_SIZE;
    while (offset < dataEndOffset) {
      RecordCursor cursor = readRecord(offset);
      records.add(cursor.record());
      offset = cursor.nextOffset();
    }
    return records;
  }

  @Override
  public void close() throws IOException {
    channel.close();
  }

  private RecordCursor readRecord(long offset) throws IOException {
    ByteBuffer fixed = ByteBuffer.allocateDirect(Integer.BYTES * 2 + Long.BYTES);
    readExactly(channel, fixed, offset);
    fixed.flip();
    int keyLength = fixed.getInt();
    int valueLength = fixed.getInt();
    long sequence = fixed.getLong();
    byte[] key = new byte[keyLength];
    ByteBuffer keyBuffer = ByteBuffer.wrap(key);
    readExactly(channel, keyBuffer, offset + fixed.capacity());
    byte[] value = null;
    long valueOffset = offset + fixed.capacity() + keyLength;
    if (valueLength >= 0) {
      value = new byte[valueLength];
      ByteBuffer valueBuffer = ByteBuffer.wrap(value);
      readExactly(channel, valueBuffer, valueOffset);
    }
    ValueRecord record =
        valueLength >= 0 ? ValueRecord.live(key, value, sequence) : ValueRecord.tombstone(key, sequence);
    return new RecordCursor(record, valueOffset + Math.max(valueLength, 0));
  }

  private static MetadataBlock readMetadata(FileChannel channel, long offset, int length, Path path)
      throws IOException {
    ByteBuffer buffer = ByteBuffer.wrap(readBytes(channel, offset, length));
    long entryCount = buffer.getLong();
    long minSequence = buffer.getLong();
    long maxSequence = buffer.getLong();
    long tableId = buffer.getLong();
    int level = buffer.getInt();
    byte[] minKey = new byte[buffer.getInt()];
    buffer.get(minKey);
    byte[] maxKey = new byte[buffer.getInt()];
    buffer.get(maxKey);
    return new MetadataBlock(
        new SSTableMetadata(
            tableId,
            level,
            path,
            minKey,
            maxKey,
            entryCount,
            minSequence,
            maxSequence,
            java.nio.file.Files.getLastModifiedTime(path).toMillis()));
  }

  private static SparseIndex readIndex(FileChannel channel, long offset, int length) throws IOException {
    ByteBuffer buffer = ByteBuffer.wrap(readBytes(channel, offset, length));
    int count = buffer.getInt();
    List<SparseIndex.IndexEntry> entries = new ArrayList<>(count);
    for (int index = 0; index < count; index++) {
      byte[] key = new byte[buffer.getInt()];
      buffer.get(key);
      long entryOffset = buffer.getLong();
      entries.add(new SparseIndex.IndexEntry(key, entryOffset));
    }
    return new SparseIndex(entries);
  }

  private static PersistentBloomFilter readBloom(FileChannel channel, long offset, int length)
      throws IOException {
    return PersistentBloomFilter.fromBytes(readBytes(channel, offset, length));
  }

  private static byte[] readBytes(FileChannel channel, long offset, int length) throws IOException {
    byte[] bytes = new byte[length];
    ByteBuffer buffer = ByteBuffer.wrap(bytes);
    readExactly(channel, buffer, offset);
    return bytes;
  }

  private static void readExactly(FileChannel channel, ByteBuffer buffer, long offset)
      throws IOException {
    while (buffer.hasRemaining()) {
      int read = channel.read(buffer, offset + buffer.position());
      if (read < 0) {
        throw new IOException("Unexpected EOF at offset " + offset);
      }
    }
  }

  private record MetadataBlock(SSTableMetadata metadata) {}

  private record RecordCursor(ValueRecord record, long nextOffset) {}
}
