package com.example.ironvault.storage.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.storage.api.StorageEngineConfig;
import com.example.ironvault.storage.domain.model.SSTableMetadata;
import com.example.ironvault.storage.domain.model.ValueRecord;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SSTableRoundTripTest {

  @TempDir Path tempDir;

  @Test
  void shouldRoundTripRecordsAndUseBloomFilterForMisses() throws Exception {
    StorageEngineConfig config =
        StorageEngineConfig.builder(tempDir).sparseIndexInterval(1).build();
    SSTableWriter writer = new SSTableWriter(config);
    SSTableMetadata metadata =
        writer.write(
            0,
            1L,
            List.of(
                ValueRecord.live("alpha".getBytes(), "one".getBytes(), 1L),
                ValueRecord.live("bravo".getBytes(), "two".getBytes(), 2L),
                ValueRecord.tombstone("charlie".getBytes(), 3L)));

    try (SSTableReader reader = SSTableReader.open(metadata.filePath())) {
      assertThat(reader.get("bravo".getBytes())).isPresent();
      assertThat(new String(reader.get("bravo".getBytes()).orElseThrow().value())).isEqualTo("two");
      assertThat(reader.get("missing".getBytes())).isEmpty();
      assertThat(reader.get("charlie".getBytes())).isPresent();
      assertThat(reader.get("charlie".getBytes()).orElseThrow().deleted()).isTrue();
    }
  }
}
