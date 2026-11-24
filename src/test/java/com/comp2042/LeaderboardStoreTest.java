package com.comp2042;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LeaderboardStoreTest {
    @TempDir
    Path directory;

    @Test
    void missingFileHasNoScoresAndDoesNotCreateAnyFiles() throws Exception {
        Path file = directory.resolve("nested/scores.csv");

        assertTrue(new LeaderboardStore(file).load().isEmpty());
        assertFalse(Files.exists(file.getParent()));
    }

    @Test
    void scoresSurviveNewInstancesWithFractionalValuesAndTimestamps() throws Exception {
        Path file = directory.resolve("nested/scores.csv");
        LeaderboardStore store = new LeaderboardStore(file);
        Instant before = Instant.now();
        store.recordScore(12.5);
        store.recordScore(150);
        store.recordScore(0);
        Instant after = Instant.now();

        List<LeaderboardStore.Entry> entries = new LeaderboardStore(file).load();

        assertEquals(List.of(150.0, 12.5, 0.0), entries.stream()
                .map(LeaderboardStore.Entry::score).toList());
        assertEquals(List.of("150", "12.5", "0"), entries.stream()
                .map(LeaderboardStore.Entry::scoreText).toList());
        for (LeaderboardStore.Entry entry : entries) {
            assertFalse(entry.playedAt().isBefore(before));
            assertFalse(entry.playedAt().isAfter(after));
        }
        try (var files = Files.list(file.getParent())) {
            assertEquals(List.of(file), files.toList());
        }
    }

    @Test
    void onlyTheTenHighestScoresArePersisted() throws Exception {
        Path file = directory.resolve("scores.csv");
        LeaderboardStore store = new LeaderboardStore(file);
        for (int score = 0; score < 15; score++) {
            store.recordScore(score);
        }
        store.recordScore(1);

        assertEquals(List.of(14.0, 13.0, 12.0, 11.0, 10.0, 9.0, 8.0, 7.0, 6.0, 5.0),
                new LeaderboardStore(file).load().stream()
                        .map(LeaderboardStore.Entry::score).toList());
        assertEquals(10, Files.readAllLines(file, StandardCharsets.UTF_8).size());
    }

    @Test
    void equalScoresAreOrderedWithTheLatestRunFirst() throws Exception {
        Path file = directory.resolve("scores.csv");
        Instant older = Instant.parse("2026-01-01T12:00:00Z");
        Instant newer = older.plusSeconds(60);
        Files.write(file, List.of("20," + older, "20," + newer), StandardCharsets.UTF_8);

        assertEquals(List.of(newer, older), new LeaderboardStore(file).load().stream()
                .map(LeaderboardStore.Entry::playedAt).toList());
    }

    @Test
    void malformedRowsDoNotHideValidScoresAndAreRemovedOnTheNextSave() throws Exception {
        Path file = directory.resolve("scores.csv");
        String time = "2026-01-01T12:00:00Z";
        Files.write(file, List.of("broken", "", "15," + time, "bad," + time,
                "NaN," + time, "Infinity," + time, "-1," + time, "10,not-a-date",
                "30," + time + ",extra"), StandardCharsets.UTF_8);
        LeaderboardStore store = new LeaderboardStore(file);

        assertEquals(List.of(15.0), store.load().stream()
                .map(LeaderboardStore.Entry::score).toList());
        store.recordScore(25);

        assertEquals(List.of(25.0, 15.0), store.load().stream()
                .map(LeaderboardStore.Entry::score).toList());
        assertEquals(2, Files.readAllLines(file, StandardCharsets.UTF_8).size());
    }

    @Test
    void invalidScoresAreRejectedWithoutCreatingAFile() {
        Path file = directory.resolve("scores.csv");
        LeaderboardStore store = new LeaderboardStore(file);

        for (double score : new double[]{-1, Double.NaN,
                Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> store.recordScore(score));
        }
        assertFalse(Files.exists(file));
    }
}
