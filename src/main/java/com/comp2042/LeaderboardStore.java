package com.comp2042;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Stores the ten best Unlimited scores locally between application sessions. */
public final class LeaderboardStore {
    /** Maximum number of ranked scores retained on disk. */
    private static final int MAX_ENTRIES = 10;
    /** Orders larger scores first and breaks ties by most recent completion. */
    private static final Comparator<Entry> RANKING = Comparator
            .comparingDouble(Entry::score).reversed()
            .thenComparing(Entry::playedAt, Comparator.reverseOrder());

    /** Absolute path of the player's UTF-8 score file. */
    private final Path file;

    /** Uses the player's home folder, independently of the game installation folder. */
    public LeaderboardStore() {
        this(Path.of(System.getProperty("user.home"), ".snake-game", "unlimited-scores.csv"));
    }

    /**
     * Uses a specific score file, which also allows tests to keep their data isolated.
     *
     * @param file path of the score file to read and write
     */
    public LeaderboardStore(Path file) {
        this.file = Objects.requireNonNull(file).toAbsolutePath().normalize();
    }

    /**
     * A completed run's score and the time at which it was recorded.
     *
     * @param score finite, nonnegative number of points
     * @param playedAt recording timestamp
     */
    public record Entry(double score, Instant playedAt) {
        /**
         * Validates the points and timestamp from a run or a saved row.
         *
         * @param score finite, nonnegative number of points
         * @param playedAt recording timestamp
         * @throws IllegalArgumentException if the score is negative or nonfinite
         * @throws NullPointerException if the timestamp is {@code null}
         */
        public Entry {
            if (!Double.isFinite(score) || score < 0) {
                throw new IllegalArgumentException("Score must be finite and nonnegative");
            }
            Objects.requireNonNull(playedAt);
        }

        /**
         * Formats whole and fractional scores without unnecessary trailing zeroes.
         *
         * @return points in plain decimal notation
         */
        public String scoreText() {
            return BigDecimal.valueOf(score).stripTrailingZeros().toPlainString();
        }
    }

    /**
     * Reads and ranks saved scores, skipping malformed rows.
     *
     * @return up to ten entries in rank order, or an empty list for a missing file
     * @throws IOException if the score file cannot be read
     */
    public List<Entry> load() throws IOException {
        if (Files.notExists(file)) {
            return List.of();
        }
        List<Entry> entries = new ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] fields = line.split(",", -1);
            if (fields.length != 2) {
                continue;
            }
            try {
                entries.add(new Entry(Double.parseDouble(fields[0]), Instant.parse(fields[1])));
            } catch (IllegalArgumentException | DateTimeException invalidRow) {
                // One damaged row should not hide the remaining scores.
            }
        }
        return rank(entries);
    }

    /**
     * Ranks the current score alongside previous entries and replaces the score file.
     *
     * @param score points from the completed run
     * @throws IllegalArgumentException if the score is negative or nonfinite
     * @throws IOException if the leaderboard cannot be read or replaced
     */
    public void recordScore(double score) throws IOException {
        Entry entry = new Entry(score, Instant.now());
        List<Entry> entries = new ArrayList<>(load());
        entries.add(entry);
        List<String> rows = rank(entries).stream()
                .map(item -> item.scoreText() + "," + item.playedAt())
                .toList();

        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "unlimited-scores-", ".tmp");
        try {
            Files.write(temporary, rows, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Sorts entries and keeps the best ten.
     *
     * @param entries candidate scores
     * @return an unmodifiable list in leaderboard order
     */
    private static List<Entry> rank(List<Entry> entries) {
        return entries.stream().sorted(RANKING).limit(MAX_ENTRIES).toList();
    }
}
