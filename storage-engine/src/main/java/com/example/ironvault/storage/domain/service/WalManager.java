package com.example.ironvault.storage.domain.service;

import com.example.ironvault.storage.domain.model.ValueRecord;
import java.io.IOException;
import java.util.List;

/**
 * Coordinates persistence and lifecycle of the write-ahead log.
 */
public interface WalManager {

  /**
   * Appends records atomically to the WAL and forces them to stable storage.
   *
   * @param records records to append
   * @throws IOException when persistence fails
   */
  void append(List<ValueRecord> records) throws IOException;

  /**
   * Replays the full WAL in append order.
   *
   * @return recovered records
   * @throws IOException when recovery fails
   */
  List<ValueRecord> recover() throws IOException;

  /**
   * Truncates the active WAL after a successful flush.
   *
   * @throws IOException when truncation fails
   */
  void reset() throws IOException;
}
