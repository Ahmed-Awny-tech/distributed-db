package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.domain.model.ValueRecord;
import com.example.ironvault.storage.domain.service.WalManager;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Append-only write-ahead log with CRC-protected batches.
 */
public final class FileWriteAheadLog implements WalManager, AutoCloseable {

  private static final int BATCH_MAGIC = 0x49575641;
  private static final int RECORD_MAGIC = 0x49575652;
  private static final int VERSION = 1;

  private final Path walPath;
  private final Crc32ChecksumProvider checksumProvider;
  private FileChannel channel;

  /**
   * Opens or creates a WAL file.
   *
   * @param walPath WAL path
   * @throws IOException when opening fails
   */
  public FileWriteAheadLog(Path walPath) throws IOException {
    this.walPath = walPath;
    this.checksumProvider = new Crc32ChecksumProvider();
    Files.createDirectories(walPath.getParent());
    this.channel =
        FileChannel.open(
            walPath,
            StandardOpenOption.CREATE,
            StandardOpenOption.READ,
            StandardOpenOption.WRITE);
    this.channel.position(this.channel.size());
  }

  @Override
  public synchronized void append(List<ValueRecord> records) throws IOException {
    if (records.isEmpty()) {
      return;
    }
    byte[] payload = serializeBatch(records);
    ByteBuffer header = ByteBuffer.allocateDirect(Integer.BYTES * 4);
    header.putInt(BATCH_MAGIC);
    header.putInt(VERSION);
    header.putInt(payload.length);
    header.putInt((int) checksumProvider.checksum(payload));
    header.flip();
    writeFully(channel, header);
    writeFully(channel, ByteBuffer.wrap(payload));
    channel.force(true);
  }

  @Override
  public synchronized List<ValueRecord> recover() throws IOException {
    List<ValueRecord> recovered = new ArrayList<>();
    try (FileChannel readChannel = FileChannel.open(walPath, StandardOpenOption.READ)) {
      long position = 0L;
      while (position < readChannel.size()) {
        ByteBuffer header = ByteBuffer.allocateDirect(Integer.BYTES * 4);
        if (!readExactly(readChannel, header, position)) {
          break;
        }
        header.flip();
        int magic = header.getInt();
        int version = header.getInt();
        int payloadLength = header.getInt();
        int checksum = header.getInt();
        if (magic != BATCH_MAGIC || version != VERSION || payloadLength < 0) {
          throw new IOException("Corrupt WAL batch header at position " + position);
        }
        byte[] payload = new byte[payloadLength];
        ByteBuffer payloadBuffer = ByteBuffer.wrap(payload);
        if (!readExactly(readChannel, payloadBuffer, position + header.capacity())) {
          throw new EOFException("Unexpected end of WAL while reading batch payload");
        }
        if ((int) checksumProvider.checksum(payload) != checksum) {
          throw new IOException("WAL checksum mismatch at position " + position);
        }
        recovered.addAll(deserializeBatch(payload));
        position += header.capacity() + payloadLength;
      }
    }
    return recovered;
  }

  @Override
  public synchronized void reset() throws IOException {
    close();
    Files.deleteIfExists(walPath);
    this.channel =
        FileChannel.open(
            walPath,
            StandardOpenOption.CREATE,
            StandardOpenOption.READ,
            StandardOpenOption.WRITE,
            StandardOpenOption.TRUNCATE_EXISTING);
  }

  @Override
  public synchronized void close() throws IOException {
    if (channel != null && channel.isOpen()) {
      channel.close();
    }
  }

  private byte[] serializeBatch(List<ValueRecord> records) throws IOException {
    try (ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(byteStream)) {
      output.writeInt(records.size());
      for (ValueRecord record : records) {
        byte[] key = record.unsafeKeyView();
        byte[] value = record.unsafeValueView();
        output.writeInt(RECORD_MAGIC);
        output.writeLong(record.sequenceNumber());
        output.writeBoolean(record.deleted());
        output.writeInt(key.length);
        output.writeInt(value == null ? -1 : value.length);
        output.write(key);
        if (value != null) {
          output.write(value);
        }
      }
      output.flush();
      return byteStream.toByteArray();
    }
  }

  private List<ValueRecord> deserializeBatch(byte[] payload) throws IOException {
    ByteBuffer buffer = ByteBuffer.wrap(payload);
    int recordCount = buffer.getInt();
    List<ValueRecord> records = new ArrayList<>(recordCount);
    for (int index = 0; index < recordCount; index++) {
      int magic = buffer.getInt();
      if (magic != RECORD_MAGIC) {
        throw new IOException("Corrupt WAL record magic");
      }
      long sequenceNumber = buffer.getLong();
      boolean deleted = buffer.get() != 0;
      int keyLength = buffer.getInt();
      int valueLength = buffer.getInt();
      byte[] key = new byte[keyLength];
      buffer.get(key);
      byte[] value = null;
      if (valueLength >= 0) {
        value = new byte[valueLength];
        buffer.get(value);
      }
      records.add(deleted ? ValueRecord.tombstone(key, sequenceNumber) : ValueRecord.live(key, value, sequenceNumber));
    }
    return records;
  }

  private static void writeFully(FileChannel channel, ByteBuffer buffer) throws IOException {
    while (buffer.hasRemaining()) {
      channel.write(buffer);
    }
  }

  private static boolean readExactly(FileChannel channel, ByteBuffer buffer, long position)
      throws IOException {
    while (buffer.hasRemaining()) {
      int read = channel.read(buffer, position + buffer.position());
      if (read < 0) {
        return false;
      }
    }
    return true;
  }
}
