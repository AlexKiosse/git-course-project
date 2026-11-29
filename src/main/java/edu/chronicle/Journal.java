package edu.chronicle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Single-process UTF-8 journal. Timestamps and date queries use UTC. */
public final class Journal {
    private final Path file;
    private final Clock clock;

    public Journal(Path file, Clock clock) {
        this.file = Objects.requireNonNull(file);
        this.clock = Objects.requireNonNull(clock);
    }

    public void add(String text) throws IOException {
        Objects.requireNonNull(text);
        if (text.isBlank() || text.contains("\n") || text.contains("\r")) {
            throw new IllegalArgumentException("Entry must be nonblank and fit on one line.");
        }
        String entry = "[" + clock.instant() + "] " + text + System.lineSeparator();
        byte[] bytes = entry.getBytes(StandardCharsets.UTF_8);
        Files.write(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public List<String> list() throws IOException {
        if (!Files.exists(file)) {
            return Collections.emptyList();
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        return Collections.unmodifiableList(lines);
    }

    public List<String> search(LocalDate date) throws IOException {
        Objects.requireNonNull(date);
        List<String> matches = new ArrayList<>();
        for (String line : list()) {
            int end = line.indexOf("] ");
            if (!line.startsWith("[") || end < 2) {
                throw new IOException("Malformed journal entry.");
            }
            try {
                LocalDate entryDate = Instant.parse(line.substring(1, end))
                        .atZone(ZoneOffset.UTC).toLocalDate();
                if (entryDate.equals(date)) {
                    matches.add(line);
                }
            } catch (DateTimeParseException e) {
                throw new IOException("Invalid timestamp in journal entry.", e);
            }
        }
        return Collections.unmodifiableList(matches);
    }
}
