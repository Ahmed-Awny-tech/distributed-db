package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import com.example.ironvault.raft.domain.port.SnapshotStore;
import java.util.Arrays;
import java.util.Optional;

/**
 * Thread-safe in-memory snapshot store.
 */
public final class InMemorySnapshotStore implements SnapshotStore {

  private volatile StoredSnapshot latest;

  @Override
  public synchronized void save(SnapshotDescriptor descriptor, byte[] snapshotBytes) {
    latest = new StoredSnapshot(descriptor, Arrays.copyOf(snapshotBytes, snapshotBytes.length));
  }

  @Override
  public synchronized Optional<StoredSnapshot> loadLatest() {
    if (latest == null) {
      return Optional.empty();
    }
    return Optional.of(new StoredSnapshot(latest.descriptor(), Arrays.copyOf(latest.snapshotBytes(), latest.snapshotBytes().length)));
  }
}

