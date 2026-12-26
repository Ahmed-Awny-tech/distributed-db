package com.example.ironvault.storage.domain.port;

/**
 * Probabilistic membership structure used to avoid unnecessary SSTable reads.
 */
public interface BloomFilter {

  /**
   * Adds a key to the filter.
   *
   * @param key binary key
   */
  void add(byte[] key);

  /**
   * Checks whether the filter might contain a key.
   *
   * @param key binary key
   * @return {@code false} when the key is definitely absent, otherwise {@code true}
   */
  boolean mightContain(byte[] key);
}
