package com.example.ironvault.storage.domain.port;

/**
 * Computes checksums for persisted records and blocks.
 */
public interface ChecksumProvider {

  /**
   * Computes a checksum for the supplied payload.
   *
   * @param payload data to checksum
   * @return checksum value
   */
  long checksum(byte[] payload);
}
