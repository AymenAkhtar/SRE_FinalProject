package sg.edu.nus.iss.se24_2ft.unit1.ca.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** One place for reading and writing the legacy CSV .dat files (A-R1). */
public final class CsvFileStore {
    private final Path path;

    public CsvFileStore(String filename) {
        this.path = Paths.get(filename);
    }

    public List<String[]> readAll() {
        try (Stream<String> lines = Files.lines(path)) {
            return lines.map(Util::splitCsv).collect(Collectors.toList());
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void writeAll(Stream<?> records) {
        try {
            Files.write(path, (Iterable<String>) records.map(Object::toString)::iterator);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
