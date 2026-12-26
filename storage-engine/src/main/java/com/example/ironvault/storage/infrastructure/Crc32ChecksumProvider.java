package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.domain.port.ChecksumProvider;
import java.util.zip.CRC32C;

/**
 * CRC32C checksum provider for WAL and SSTable payload integrity.
 */
public final class Crc32ChecksumProvider implements ChecksumProvider {

  @Override
  public long checksum(byte[] payload) {
    CRC32C crc32c = new CRC32C();
    crc32c.update(payload, 0, payload.length);
    return crc32c.getValue();
  }
}
