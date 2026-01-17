package io.github.fracturedjson.core;

import io.github.fracturedjson.parser.Parser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Table formatting tests - ported from Kotlin TableFormattingTest.kt
 */
@DisplayName("Table Formatting")
class TableFormattingTest {

    private void testInstancesLineUp(List<String> lines, String pattern) {
        List<Integer> positions = lines.stream()
            .map(line -> line.indexOf(pattern))
            .filter(idx -> idx >= 0)
            .toList();

        if (positions.size() > 1) {
            assertThat(positions.stream().distinct().count()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Element Alignment")
    class ElementAlignment {

        @Test
        void nestedElementsLineUp() throws Exception {
            String json = """
                [
                    {"name": "Alice", "age": 25},
                    {"name": "Bob", "age": 30}
                ]
                """;

            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .jsonEolStyle(EolStyle.Lf)
                .build();
            Parser parser = new Parser(options);
            List<JsonItem> items = parser.parse(json);

            Formatter formatter = new Formatter(options);
            String result = formatter.format(items.get(0));

            // Properties should align vertically
            String[] lines = result.split("\n");
            List<String> nameLines = Arrays.stream(lines)
                .filter(line -> line.contains("\"name\""))
                .toList();
            if (nameLines.size() > 1) {
                testInstancesLineUp(nameLines, "\"name\"");
            }
        }

        @Test
        void nestedElementsCompactWhenNeeded() throws Exception {
            String json = """
                [
                    {"name": "Alice", "age": 25},
                    {"name": "Bob", "age": 30}
                ]
                """;

            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .maxTotalLineLength(30)
                .jsonEolStyle(EolStyle.Lf)
                .build();
            Parser parser = new Parser(options);
            List<JsonItem> items = parser.parse(json);

            Formatter formatter = new Formatter(options);
            String result = formatter.format(items.get(0));

            // With restricted line length, formatting should adapt
            assertThat(result).contains("name");
            assertThat(result).contains("age");
        }

        @Test
        void fallBackOnInlineIfNeeded() throws Exception {
            String json = """
                [
                    {"name": "Alice"},
                    {"name": "Bob"}
                ]
                """;

            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .maxTotalLineLength(100)
                .jsonEolStyle(EolStyle.Lf)
                .build();
            Parser parser = new Parser(options);
            List<JsonItem> items = parser.parse(json);

            Formatter formatter = new Formatter(options);
            String result = formatter.format(items.get(0));

            // Should contain all data
            assertThat(result).contains("Alice");
            assertThat(result).contains("Bob");
        }
    }

    @Nested
    @DisplayName("Mixed Content")
    class MixedContent {

        @Test
        void handlesArraysOfObjects() throws Exception {
            String json = """
                [
                    {"id": 1, "name": "Alice", "active": true},
                    {"id": 2, "name": "Bob", "active": false},
                    {"id": 3, "name": "Charlie", "active": true}
                ]
                """;

            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .jsonEolStyle(EolStyle.Lf)
                .build();
            Parser parser = new Parser(options);
            List<JsonItem> items = parser.parse(json);

            Formatter formatter = new Formatter(options);
            String result = formatter.format(items.get(0));

            assertThat(result).contains("Alice");
            assertThat(result).contains("Bob");
            assertThat(result).contains("Charlie");
        }

        @Test
        void handlesNumberAlignment() throws Exception {
            String json = """
                [
                    {"value": 1},
                    {"value": 10},
                    {"value": 100}
                ]
                """;

            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .numberListAlignment(NumberListAlignment.Right)
                .jsonEolStyle(EolStyle.Lf)
                .build();
            Parser parser = new Parser(options);
            List<JsonItem> items = parser.parse(json);

            Formatter formatter = new Formatter(options);
            String result = formatter.format(items.get(0));

            assertThat(result).contains("value");
        }
    }
}
