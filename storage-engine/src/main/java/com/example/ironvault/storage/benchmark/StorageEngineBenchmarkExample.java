package com.example.ironvault.storage.benchmark;

import com.example.ironvault.storage.api.IronVaultStorageEngine;
import com.example.ironvault.storage.api.StorageEngineConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Small benchmarking example for exercising write, flush, and read throughput locally.
 *
 * <p>This is intentionally lightweight and does not replace rigorous JMH benchmarking.
 */
public final class StorageEngineBenchmarkExample {

  private StorageEngineBenchmarkExample() {}

  /**
   * Runs a local benchmark against a temporary directory.
   *
   * @param args optional first argument for operation count
   * @throws Exception when the benchmark fails
   */
  public static void main(String[] args) throws Exception {
    int operations = args.length == 0 ? 50_000 : Integer.parseInt(args[0]);
    Path directory = Files.createTempDirectory("ironvault-benchmark");
    StorageEngineConfig config =
        StorageEngineConfig.builder(directory)
            .memtableFlushThresholdBytes(2L * 1024L * 1024L)
            .sparseIndexInterval(32)
            .maxLevelZeroSstables(4)
            .build();

    long writeStart = System.nanoTime();
    try (IronVaultStorageEngine engine = IronVaultStorageEngine.open(config)) {
      for (int index = 0; index < operations; index++) {
        engine
            .put(
                ("key-%07d".formatted(index)).getBytes(StandardCharsets.UTF_8),
                ("value-%07d".formatted(index)).getBytes(StandardCharsets.UTF_8))
            .join();
      }
      engine.flushMemtable().join();
      long writeDuration = System.nanoTime() - writeStart;

      long readStart = System.nanoTime();
      for (int index = 0; index < operations; index++) {
        int keyIndex = ThreadLocalRandom.current().nextInt(operations);
        engine.get(("key-%07d".formatted(keyIndex)).getBytes(StandardCharsets.UTF_8)).join();
      }
      long readDuration = System.nanoTime() - readStart;

      System.out.printf(
          "writes=%d writeThroughput=%.2f ops/s readThroughput=%.2f ops/s%n",
          operations,
          operations / (writeDuration / 1_000_000_000.0),
          operations / (readDuration / 1_000_000_000.0));
    }
  }
}
