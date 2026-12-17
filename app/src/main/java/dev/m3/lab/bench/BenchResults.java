package dev.m3.lab.bench;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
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

    public List<BenchRun> load(String lab) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .map(p -> mapper.readValue(p.toFile(), BenchRun.class))
                    .filter(r -> lab.equals(r.lab()))
                    .sorted(Comparator.comparingInt(BenchRun::users)
                            .thenComparing(r -> "before".equals(r.variant()) ? 0 : 1))
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
