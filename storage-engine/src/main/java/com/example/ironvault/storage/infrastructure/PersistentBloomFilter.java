package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.domain.port.BloomFilter;
import java.nio.ByteBuffer;
import java.util.BitSet;

/**
 * Persistable bloom filter used by SSTables.
 */
public final class PersistentBloomFilter implements BloomFilter {

  private final BitSet bits;
  private final int bitSize;
  private final int hashFunctions;

  /**
   * Creates a bloom filter sized for the expected key count.
   *
   * @param expectedKeys expected number of inserted keys
   * @param bitsPerKey filter density
   */
  public PersistentBloomFilter(int expectedKeys, int bitsPerKey) {
    this(Math.max(64, expectedKeys * bitsPerKey), Math.max(2, Math.round(bitsPerKey * 0.69F)), new BitSet());
  }

  private PersistentBloomFilter(int bitSize, int hashFunctions, BitSet bits) {
    this.bitSize = bitSize;
    this.hashFunctions = hashFunctions;
    this.bits = bits;
  }

  /**
   * Deserializes a bloom filter.
   *
   * @param bytes serialized bytes
   * @return deserialized bloom filter
   */
  public static PersistentBloomFilter fromBytes(byte[] bytes) {
    ByteBuffer buffer = ByteBuffer.wrap(bytes);
    int bitSize = buffer.getInt();
    int hashFunctions = buffer.getInt();
    byte[] bitPayload = new byte[buffer.getInt()];
    buffer.get(bitPayload);
    return new PersistentBloomFilter(bitSize, hashFunctions, BitSet.valueOf(bitPayload));
  }

  @Override
  public void add(byte[] key) {
    long hash1 = hash64(key, 0x9E3779B97F4A7C15L);
    long hash2 = hash64(key, 0xC2B2AE3D27D4EB4FL);
    for (int index = 0; index < hashFunctions; index++) {
      int bitIndex = (int) Math.floorMod(hash1 + (long) index * hash2, bitSize);
      bits.set(bitIndex);
    }
  }

  @Override
  public boolean mightContain(byte[] key) {
    long hash1 = hash64(key, 0x9E3779B97F4A7C15L);
    long hash2 = hash64(key, 0xC2B2AE3D27D4EB4FL);
    for (int index = 0; index < hashFunctions; index++) {
      int bitIndex = (int) Math.floorMod(hash1 + (long) index * hash2, bitSize);
      if (!bits.get(bitIndex)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Serializes the bloom filter.
   *
   * @return serialized bytes
   */
  public byte[] toBytes() {
    byte[] payload = bits.toByteArray();
    ByteBuffer buffer = ByteBuffer.allocate(Integer.BYTES * 3 + payload.length);
    buffer.putInt(bitSize);
    buffer.putInt(hashFunctions);
    buffer.putInt(payload.length);
    buffer.put(payload);
    return buffer.array();
  }

  private static long hash64(byte[] key, long seed) {
    long hash = seed;
    for (byte value : key) {
      hash ^= value & 0xFFL;
      hash *= 0x100000001B3L;
      hash ^= hash >>> 32;
    }
    hash ^= hash >>> 33;
    hash *= 0xff51afd7ed558ccdL;
    hash ^= hash >>> 33;
    hash *= 0xc4ceb9fe1a85ec53L;
    hash ^= hash >>> 33;
    return hash;
  }
}
