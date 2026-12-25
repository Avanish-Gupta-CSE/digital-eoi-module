package com.uco.eoi;

import static org.assertj.core.api.Assertions.assertThat;

import com.uco.eoi.report.Form;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Rules of .opencode/guardrails/security-and-integrity.md that a grep cannot see. */
class GuardrailsTest {

    @Test
    @DisplayName("every DELETE is tied to its report (rule 5)")
    void everyDelete_namesItsReport() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                Matcher m = Pattern.compile("\"DELETE FROM[^;]*;").matcher(Files.readString(file));
                while (m.find()) {
                    assertThat(m.group()).as(file.toString()).contains("report_id");
                }
            }
        }
    }

    @Test
    @DisplayName("the names Store puts into SQL are plain identifiers")
    void formNames_arePlainIdentifiers() {
        for (Form.Section section : Form.SECTIONS) {
            List<Form.Section> all = section.child() == null ? List.of(section) : List.of(section, section.child());
            all.forEach(s -> {
                assertThat(s.table()).matches("eoi_[a-z0-9_]+");
                s.fields().forEach(f -> assertThat(f.name()).matches("[a-z][a-z0-9_]*"));
            });
        }
    }
}
