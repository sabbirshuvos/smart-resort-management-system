package com.srms.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Static checks on the Flyway files. They cannot prove the SQL runs on MySQL (the test profile uses H2 with
 * Flyway disabled), so a real MySQL run is still needed; see README "Verifying locally".
 */
class MigrationFilesTest {

    private static final Path DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern NAME = Pattern.compile("V(\\d+)__[a-z0-9_]+\\.sql");

    private List<Path> files() throws IOException {
        try (Stream<Path> s = Files.list(DIR)) {
            return s.filter(p -> p.getFileName().toString().endsWith(".sql")).sorted().toList();
        }
    }

    @Test
    void versionsAreContiguousFromV1AndNamesAreValid() throws IOException {
        List<Integer> versions = files().stream().map(p -> {
            Matcher m = NAME.matcher(p.getFileName().toString());
            assertThat(m.matches()).as(p.getFileName().toString()).isTrue();
            return Integer.parseInt(m.group(1));
        }).sorted().toList();
        for (int i = 0; i < versions.size(); i++) {
            assertThat(versions.get(i)).isEqualTo(i + 1);
        }
        assertThat(versions).hasSizeGreaterThanOrEqualTo(11);
    }

    @Test
    void newMigrationsNeverDropOrTruncateExistingData() throws IOException {
        for (Path p : files()) {
            int v = Integer.parseInt(p.getFileName().toString().replaceAll("^V(\\d+)__.*", "$1"));
            if (v < 4) {
                continue;
            }
            String sql = Files.readString(p, StandardCharsets.UTF_8).toLowerCase();
            assertThat(sql).as(p.getFileName().toString()).doesNotContain("drop table");
            assertThat(sql).as(p.getFileName().toString()).doesNotContain("truncate ");
            assertThat(sql).as(p.getFileName().toString()).doesNotContain("drop database");
        }
    }

    @Test
    void migrationsContainNoSecrets() throws IOException {
        for (Path p : files()) {
            String sql = Files.readString(p, StandardCharsets.UTF_8).toLowerCase();
            assertThat(sql).as(p.getFileName().toString()).doesNotContain("$2a$").doesNotContain("password123");
        }
    }
}
