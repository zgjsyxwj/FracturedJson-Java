package io.github.fracturedjson;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.fracturedjson.core.FracturedJsonException;
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.core.Formatter;
import io.github.fracturedjson.core.JsonItem;
import io.github.fracturedjson.jackson.JacksonFormatter;
import io.github.fracturedjson.parser.Parser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Basic smoke tests to verify end-to-end functionality.
 */
class SmokeTest {

    @Test
    void shouldParseAndFormatSimpleObject() throws FracturedJsonException {
        // Given
        String input = "{\"name\":\"John\",\"age\":30}";
        Parser parser = new Parser();
        Formatter formatter = new Formatter();

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.format(items, 0);

        // Then
        assertThat(output).isNotEmpty();
        assertThat(output).contains("name");
        assertThat(output).contains("John");
        assertThat(output).contains("age");
        assertThat(output).contains("30");
    }

    @Test
    void shouldParseAndFormatArray() throws FracturedJsonException {
        // Given
        String input = "[1,2,3,4,5]";
        Parser parser = new Parser();
        Formatter formatter = new Formatter();

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.format(items, 0);

        // Then
        assertThat(output).isNotEmpty();
        assertThat(output).contains("1");
        assertThat(output).contains("5");
    }

    @Test
    void shouldMinifyJson() throws FracturedJsonException {
        // Given
        String input = """
            {
              "name": "John",
              "age": 30,
              "city": "New York"
            }
            """;
        Parser parser = new Parser();
        Formatter formatter = new Formatter();

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.minify(items);

        // Then
        assertThat(output).isEqualTo("{\"name\":\"John\",\"age\":30,\"city\":\"New York\"}");
    }

    @Test
    void shouldHandleNestedStructures() throws FracturedJsonException {
        // Given
        String input = """
            {
              "user": {
                "name": "Alice",
                "contacts": ["email", "phone"]
              }
            }
            """;
        Parser parser = new Parser();
        Formatter formatter = new Formatter();

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.format(items, 0);

        // Then
        assertThat(output).isNotEmpty();
        assertThat(output).contains("user");
        assertThat(output).contains("Alice");
        assertThat(output).contains("contacts");
        assertThat(output).contains("email");
    }

    @Test
    void shouldFormatWithCustomOptions() throws FracturedJsonException {
        // Given
        String input = "[1,2,3,4,5]";
        Parser parser = new Parser();
        FracturedJsonOptions options = FracturedJsonOptions.builder()
            .maxTotalLineLength(10)  // Force array to expand
            .build();
        Formatter formatter = new Formatter(options);

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.format(items, 0);

        // Then
        assertThat(output).contains("\n");  // Should have newlines due to short max length
    }

    @Test
    void shouldWorkWithJacksonIntegration() throws Exception {
        // Given
        ObjectMapper mapper = new ObjectMapper();
        String json = "{\"name\":\"Bob\",\"age\":25}";

        // When
        String formatted = JacksonFormatter.formatJson(mapper, json);

        // Then
        assertThat(formatted).isNotEmpty();
        assertThat(formatted).contains("name");
        assertThat(formatted).contains("Bob");
    }

    @Test
    void shouldFormatJacksonObject() {
        // Given
        ObjectMapper mapper = new ObjectMapper();
        TestData data = new TestData("Charlie", 35);

        // When
        String formatted = JacksonFormatter.formatObject(mapper, data);

        // Then
        assertThat(formatted).isNotEmpty();
        assertThat(formatted).contains("Charlie");
        assertThat(formatted).contains("35");
    }

    @Test
    void shouldMinifyJacksonNode() throws Exception {
        // Given
        ObjectMapper mapper = new ObjectMapper();
        String json = """
            {
              "x": 1,
              "y": 2
            }
            """;
        JsonNode node = mapper.readTree(json);

        // When
        String minified = JacksonFormatter.minify(node);

        // Then
        assertThat(minified).isEqualTo("{\"x\":1,\"y\":2}");
    }

    @Test
    void shouldHandleAllJsonTypes() throws FracturedJsonException {
        // Given
        String input = """
            {
              "nullValue": null,
              "boolTrue": true,
              "boolFalse": false,
              "number": 42,
              "float": 3.14,
              "string": "hello",
              "array": [1, 2],
              "object": {"nested": "value"}
            }
            """;
        Parser parser = new Parser();
        Formatter formatter = new Formatter();

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.format(items, 0);

        // Then
        assertThat(output).contains("null");
        assertThat(output).contains("true");
        assertThat(output).contains("false");
        assertThat(output).contains("42");
        assertThat(output).contains("3.14");
        assertThat(output).contains("hello");
        assertThat(output).contains("nested");
    }

    @Test
    void shouldPreserveStringEscapes() throws FracturedJsonException {
        // Given
        String input = "{\"text\":\"Hello\\nWorld\\t!\"}";
        Parser parser = new Parser();
        Formatter formatter = new Formatter();

        // When
        List<JsonItem> items = parser.parse(input);
        String output = formatter.format(items, 0);

        // Then
        assertThat(output).contains("\\n");
        assertThat(output).contains("\\t");
    }

    /**
     * Simple test data class for Jackson serialization tests.
     */
    private record TestData(String name, int age) {
    }
}
