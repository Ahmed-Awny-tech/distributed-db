package com.example.ironvault.storage.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.storage.domain.model.ValueRecord;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileWriteAheadLogTest {

  @TempDir Path tempDir;

  @Test
  void shouldRecoverRecordsInAppendOrder() throws Exception {
    Path walPath = tempDir.resolve("wal").resolve("active.wal");
    try (FileWriteAheadLog wal = new FileWriteAheadLog(walPath)) {
      wal.append(
          List.of(
              ValueRecord.live("alpha".getBytes(), "one".getBytes(), 1L),
              ValueRecord.tombstone("beta".getBytes(), 2L)));
    }

    try (FileWriteAheadLog wal = new FileWriteAheadLog(walPath)) {
      List<ValueRecord> recovered = wal.recover();
      assertThat(recovered).hasSize(2);
      assertThat(new String(recovered.get(0).key())).isEqualTo("alpha");
      assertThat(new String(recovered.get(0).value())).isEqualTo("one");
      assertThat(recovered.get(1).deleted()).isTrue();
    }
  }
}
