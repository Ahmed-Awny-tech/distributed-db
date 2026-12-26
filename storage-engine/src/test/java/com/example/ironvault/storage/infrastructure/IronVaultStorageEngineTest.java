package com.example.ironvault.storage.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.storage.api.IronVaultStorageEngine;
import com.example.ironvault.storage.api.StorageEngineConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IronVaultStorageEngineTest {

  @TempDir Path tempDir;

  @Test
  void shouldWriteFlushRecoverAndReadLatestValues() throws Exception {
    StorageEngineConfig config =
        StorageEngineConfig.builder(tempDir)
            .memtableFlushThresholdBytes(128)
            .sparseIndexInterval(1)
            .maxLevelZeroSstables(2)
            .build();

    try (IronVaultStorageEngine engine = IronVaultStorageEngine.open(config)) {
      engine.put(bytes("alpha"), bytes("v1")).join();
      engine.put(bytes("bravo"), bytes("v1")).join();
      engine.flushMemtable().join();
      engine.put(bytes("alpha"), bytes("v2")).join();
      engine.delete(bytes("bravo")).join();
      engine.flushMemtable().join();
      engine.compact().join();
    }

    try (IronVaultStorageEngine engine = IronVaultStorageEngine.open(config)) {
      assertThat(new String(engine.get(bytes("alpha")).join().orElseThrow().value(), StandardCharsets.UTF_8))
          .isEqualTo("v2");
      assertThat(engine.get(bytes("bravo")).join()).isEmpty();
    }
  }

  private byte[] bytes(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }
}
