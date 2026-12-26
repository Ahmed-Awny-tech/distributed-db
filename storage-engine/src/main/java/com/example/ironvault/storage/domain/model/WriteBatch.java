package com.example.ironvault.storage.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Immutable batch of write operations applied atomically to the WAL and memtable.
 */
public final class WriteBatch {

  private final List<Mutation> mutations;

  /**
   * Creates a batch from the supplied mutations.
   *
   * @param mutations operations to apply atomically
   */
  public WriteBatch(List<Mutation> mutations) {
    this.mutations = List.copyOf(Objects.requireNonNull(mutations, "mutations"));
  }

  /**
   * Starts building a new write batch.
   *
   * @return mutable builder
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Returns the immutable mutations in this batch.
   *
   * @return mutations
   */
  public List<Mutation> mutations() {
    return mutations;
  }

  /**
   * Mutable builder for {@link WriteBatch}.
   */
  public static final class Builder {

    private final List<Mutation> mutations = new ArrayList<>();

    /**
     * Adds a put mutation to the batch.
     *
     * @param key binary key
     * @param value binary value
     * @return this builder
     */
    public Builder put(byte[] key, byte[] value) {
      mutations.add(Mutation.put(key, value));
      return this;
    }

    /**
     * Adds a delete mutation to the batch.
     *
     * @param key binary key
     * @return this builder
     */
    public Builder delete(byte[] key) {
      mutations.add(Mutation.delete(key));
      return this;
    }

    /**
     * Builds the batch.
     *
     * @return immutable write batch
     */
    public WriteBatch build() {
      return new WriteBatch(mutations);
    }
  }

  /**
   * Single key mutation within a batch.
   *
   * @param type operation type
   * @param key binary key
   * @param value binary value, or {@code null} for deletes
   */
  public record Mutation(Type type, byte[] key, byte[] value) {

    /**
     * Creates a put mutation.
     *
     * @param key binary key
     * @param value binary value
     * @return put mutation
     */
    public static Mutation put(byte[] key, byte[] value) {
      return new Mutation(Type.PUT, key, value);
    }

    /**
     * Creates a delete mutation.
     *
     * @param key binary key
     * @return delete mutation
     */
    public static Mutation delete(byte[] key) {
      return new Mutation(Type.DELETE, key, null);
    }

    /**
     * Creates an immutable mutation.
     *
     * @param type mutation type
     * @param key binary key
     * @param value binary value, or {@code null}
     */
    public Mutation {
      type = Objects.requireNonNull(type, "type");
      key = java.util.Arrays.copyOf(Objects.requireNonNull(key, "key"), key.length);
      value = value == null ? null : java.util.Arrays.copyOf(value, value.length);
      if (type == Type.PUT && value == null) {
        throw new IllegalArgumentException("Put mutations must contain a value");
      }
    }

    @Override
    public byte[] key() {
      return java.util.Arrays.copyOf(key, key.length);
    }

    @Override
    public byte[] value() {
      return value == null ? null : java.util.Arrays.copyOf(value, value.length);
    }
  }

  /** Mutation type. */
  public enum Type {
    PUT,
    DELETE
  }
}
