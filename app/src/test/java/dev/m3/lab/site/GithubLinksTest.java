package dev.m3.lab.site;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Every "view the code on GitHub" link on the pages must point at a file that exists in this repo. */
class GithubLinksTest {

    private static final Pattern LINK =
            Pattern.compile("https://github\\.com/tjdxosla911/bottleneck-lab/blob/main/([^\"'#?\\s]+)");

    @Test
    void links_point_at_existing_files() throws IOException {
        Path repo = Path.of("..").toAbsolutePath().normalize();
        Path templates = Path.of("src/main/resources/templates");
        List<String> broken = new ArrayList<>();
        int checked = 0;
        try (Stream<Path> files = Files.walk(templates)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".html")).toList()) {
                Matcher m = LINK.matcher(Files.readString(f));
                while (m.find()) {
                    checked++;
                    if (!Files.exists(repo.resolve(m.group(1)))) {
                        broken.add(f.getFileName() + " -> " + m.group(1));
                    }
                }
            }
        }
        assertThat(checked).as("links found").isGreaterThan(10);
        assertThat(broken).as("links to files that do not exist").isEmpty();
    }
}
