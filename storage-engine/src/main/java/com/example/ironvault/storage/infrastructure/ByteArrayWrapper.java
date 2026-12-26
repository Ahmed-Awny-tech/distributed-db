package com.example.ironvault.storage.infrastructure;

import java.util.Arrays;

final class ByteArrayWrapper implements Comparable<ByteArrayWrapper> {

  private final byte[] value;
  private final int hashCode;

  private ByteArrayWrapper(byte[] value, boolean copy) {
    this.value = copy ? Arrays.copyOf(value, value.length) : value;
    this.hashCode = Arrays.hashCode(this.value);
  }

  static ByteArrayWrapper copyOf(byte[] value) {
    return new ByteArrayWrapper(value, true);
  }

  static ByteArrayWrapper wrapUnsafe(byte[] value) {
    return new ByteArrayWrapper(value, false);
  }

  byte[] copy() {
    return Arrays.copyOf(value, value.length);
  }

  byte[] unsafeBytes() {
    return value;
  }

  @Override
  public int compareTo(ByteArrayWrapper other) {
    return compare(value, other.value);
  }

  static int compare(byte[] left, byte[] right) {
    int limit = Math.min(left.length, right.length);
    for (int index = 0; index < limit; index++) {
      int comparison = Integer.compareUnsigned(left[index] & 0xFF, right[index] & 0xFF);
      if (comparison != 0) {
        return comparison;
      }
    }
    return Integer.compare(left.length, right.length);
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }
    if (!(object instanceof ByteArrayWrapper other)) {
      return false;
    }
    return Arrays.equals(value, other.value);
  }

  @Override
  public int hashCode() {
    return hashCode;
  }
}
