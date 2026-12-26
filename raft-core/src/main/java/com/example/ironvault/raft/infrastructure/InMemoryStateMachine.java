package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.domain.model.LogEntry;
import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import com.example.ironvault.raft.domain.port.StateMachine;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Simple append-only state machine used by tests and simulations.
 */
public final class InMemoryStateMachine implements StateMachine {

  private final List<byte[]> appliedEntries = new ArrayList<>();

  @Override
  public synchronized void apply(LogEntry entry) {
    if (entry.entryKind() == LogEntry.EntryKind.COMMAND) {
      appliedEntries.add(entry.payload());
    }
  }

  @Override
  public synchronized byte[] snapshot(String snapshotId, long lastIncludedIndex, long lastIncludedTerm) {
    try (ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(byteStream)) {
      output.writeInt(appliedEntries.size());
      for (byte[] value : appliedEntries) {
        output.writeInt(value.length);
        output.write(value);
      }
      output.flush();
      return byteStream.toByteArray();
    } catch (IOException exception) {
      throw new IllegalStateException("Unexpected in-memory snapshot failure", exception);
    }
  }

  @Override
  public synchronized void installSnapshot(SnapshotDescriptor descriptor, byte[] snapshotBytes) {
    appliedEntries.clear();
    try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(snapshotBytes))) {
      int count = input.readInt();
      for (int index = 0; index < count; index++) {
        byte[] value = new byte[input.readInt()];
        input.readFully(value);
        appliedEntries.add(value);
      }
    } catch (IOException exception) {
      throw new IllegalArgumentException("Invalid snapshot bytes", exception);
    }
  }

  /**
   * Returns the applied command count.
   *
   * @return applied command count
   */
  public synchronized int appliedCommandCount() {
    return appliedEntries.size();
  }

  /**
   * Returns a defensive copy of applied command payloads.
   *
   * @return command payloads
   */
  public synchronized List<byte[]> appliedPayloads() {
    return appliedEntries.stream().map(byte[]::clone).toList();
  }
}

