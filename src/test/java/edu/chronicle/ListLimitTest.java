package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ListLimitTest {
    @TempDir Path directory;

    @Test void showsLastNEntries() throws Exception {
        Path file = directory.resolve("limit-journal.txt");
        Files.write(file, List.of("Первая", "Вторая", "Третья"), StandardCharsets.UTF_8);
        assertEquals(List.of("Вторая", "Третья"), listLimit(file, 2));
    }

    @Test void whenLimitExceedsCountShowsAll() throws Exception {
        Path file = directory.resolve("limit-journal.txt");
        List<String> lines = List.of("Первая", "Вторая", "Третья");
        Files.write(file, lines, StandardCharsets.UTF_8);
        assertEquals(lines, listLimit(file, 5));
    }

    @Test void missingJournalIsEmpty() throws Exception {
        assertTrue(listLimit(directory.resolve("missing.txt"), 3).isEmpty());
    }

    @Test void rejectsInvalidLimit() {
        for (String bad : List.of("0", "-1", "x")) {
            assertThrows(IllegalArgumentException.class,
                    () -> ChronicleCli.run(new String[]{"list", "--limit", bad}));
        }
    }

    private static List<String> listLimit(Path file, int limit) throws IOException {
        String key = "chronicle.file";
        String prev = System.getProperty(key);
        System.setProperty(key, file.toString());
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream old = System.out;
        System.setOut(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            ChronicleCli.run(new String[]{"list", "--limit", Integer.toString(limit)});
        } finally {
            System.setOut(old);
            if (prev == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, prev);
            }
        }
        return buf.toString(StandardCharsets.UTF_8).lines().collect(Collectors.toList());
    }
}