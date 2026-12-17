package dev.m3.lab.site;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

/**
 * Reads the JSON files the k6 runs write (bench/results, mounted read-only).
 * A new benchmark run shows up on the page without a redeploy.
 */
@Component
public class BenchResults {

    private final Path dir;
    private final ObjectMapper mapper;

    public BenchResults(@Value("${lab.bench.results-dir:/results}") Path dir, ObjectMapper mapper) {
        this.dir = dir;
        this.mapper = mapper;
    }

    /** A lab that writes one file holding the whole run (e.g. Lab 3 query cases). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> loadSingle(String lab) {
        Path file = dir.resolve(lab + ".json");
        if (!Files.isRegularFile(file)) {
            return Map.of();
        }
        return (Map<String, Object>) mapper.readValue(file.toFile(), Map.class);
    }

    /** Raw bytes of a recorded time series (bench/results/series/NAME.json), or null. */
    public byte[] series(String name) {
        if (!name.matches("[a-z0-9-]{1,60}")) {
            return null;
        }
        Path file = dir.resolve("series").resolve(name + ".json");
        try {
            return Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
        } catch (IOException e) {
            return null;
        }
    }

    public List<BenchRun> load(String lab) {
        return load(lab, BenchRun.class, BenchRun::lab, BenchRun::users, BenchRun::variant);
    }

    public <T> List<T> load(String lab, Class<T> type, Function<T, String> labOf,
                            ToIntFunction<T> usersOf, Function<T, String> variantOf) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .map(p -> mapper.readValue(p.toFile(), Map.class))
                    .filter(m -> lab.equals(m.get("lab")))
                    .map(m -> mapper.convertValue(m, type))
                    .sorted(Comparator.comparingInt(usersOf)
                            .thenComparing(r -> "before".equals(variantOf.apply(r)) ? 0 : 1))
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
