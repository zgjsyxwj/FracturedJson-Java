package io.github.fracturedjson.jackson;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.fracturedjson.core.Formatter;
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.core.JsonItem;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/**
 * High-level API for formatting JSON with Jackson integration.
 * <p>
 * This class provides static utility methods for formatting JSON using
 * Jackson's JsonNode types with FracturedJson's formatting capabilities.
 */
public final class JacksonFormatter {
    private JacksonFormatter() {
        // Utility class
    }

    // ==================== JsonNode Formatting ====================

    /**
     * Formats a JsonNode using FracturedJson formatting.
     *
     * @param node the JsonNode to format
     * @return formatted JSON string
     */
    public static String format(JsonNode node) {
        return format(node, FracturedJsonOptions.recommended());
    }

    /**
     * Formats a JsonNode using FracturedJson formatting with custom options.
     *
     * @param node the JsonNode to format
     * @param options formatting options
     * @return formatted JSON string
     */
    public static String format(JsonNode node, FracturedJsonOptions options) {
        JsonItem item = JsonNodeConverter.convert(node);
        return new Formatter(options).format(item);
    }

    /**
     * Formats a JsonNode to a Writer.
     *
     * @param node the JsonNode to format
     * @param writer the Writer to write to
     * @param options formatting options
     */
    public static void format(JsonNode node, Writer writer, FracturedJsonOptions options) {
        JsonItem item = JsonNodeConverter.convert(node);
        new Formatter(options).format(List.of(item), 0, writer);
    }

    /**
     * Formats a JsonNode to a Writer with default options.
     *
     * @param node the JsonNode to format
     * @param writer the Writer to write to
     */
    public static void format(JsonNode node, Writer writer) {
        format(node, writer, FracturedJsonOptions.recommended());
    }

    /**
     * Minifies a JsonNode.
     *
     * @param node the JsonNode to minify
     * @return minified JSON string
     */
    public static String minify(JsonNode node) {
        JsonItem item = JsonNodeConverter.convert(node);
        return new Formatter().minify(List.of(item));
    }

    /**
     * Converts a JsonNode to a JsonItem tree.
     *
     * @param node the JsonNode to convert
     * @return JsonItem representation
     */
    public static JsonItem toJsonItem(JsonNode node) {
        return JsonNodeConverter.convert(node);
    }

    // ==================== String Formatting with ObjectMapper ====================

    /**
     * Parses JSON and reformats it with FracturedJson.
     *
     * @param mapper the ObjectMapper to use for parsing
     * @param json the JSON string to format
     * @return formatted JSON string
     * @throws JsonProcessingException if JSON parsing fails
     */
    public static String formatJson(ObjectMapper mapper, String json) throws JsonProcessingException {
        return formatJson(mapper, json, FracturedJsonOptions.recommended());
    }

    /**
     * Parses JSON and reformats it with FracturedJson using custom options.
     *
     * @param mapper the ObjectMapper to use for parsing
     * @param json the JSON string to format
     * @param options formatting options
     * @return formatted JSON string
     * @throws JsonProcessingException if JSON parsing fails
     */
    public static String formatJson(ObjectMapper mapper, String json, FracturedJsonOptions options)
        throws JsonProcessingException {
        JsonNode node = mapper.readTree(json);
        return format(node, options);
    }

    /**
     * Parses JSON and minifies it.
     *
     * @param mapper the ObjectMapper to use for parsing
     * @param json the JSON string to minify
     * @return minified JSON string
     * @throws JsonProcessingException if JSON parsing fails
     */
    public static String minifyJson(ObjectMapper mapper, String json) throws JsonProcessingException {
        JsonNode node = mapper.readTree(json);
        return minify(node);
    }

    // ==================== Object Serialization ====================

    /**
     * Serializes an object and formats it with FracturedJson.
     *
     * @param mapper the ObjectMapper to use for serialization
     * @param value the object to serialize
     * @return formatted JSON string
     */
    public static String formatObject(ObjectMapper mapper, Object value) {
        return formatObject(mapper, value, FracturedJsonOptions.recommended());
    }

    /**
     * Serializes an object and formats it with FracturedJson using custom options.
     *
     * @param mapper the ObjectMapper to use for serialization
     * @param value the object to serialize
     * @param options formatting options
     * @return formatted JSON string
     */
    public static String formatObject(ObjectMapper mapper, Object value, FracturedJsonOptions options) {
        JsonNode node = mapper.valueToTree(value);
        return format(node, options);
    }

    /**
     * Serializes an object and minifies it.
     *
     * @param mapper the ObjectMapper to use for serialization
     * @param value the object to serialize
     * @return minified JSON string
     */
    public static String minifyObject(ObjectMapper mapper, Object value) {
        JsonNode node = mapper.valueToTree(value);
        return minify(node);
    }

    /**
     * Serializes an object and writes formatted JSON to a Writer.
     *
     * @param mapper the ObjectMapper to use for serialization
     * @param value the object to serialize
     * @param writer the Writer to write to
     * @param options formatting options
     * @throws IOException if writing fails
     */
    public static void formatObject(ObjectMapper mapper, Object value, Writer writer,
                                    FracturedJsonOptions options) throws IOException {
        JsonNode node = mapper.valueToTree(value);
        format(node, writer, options);
    }

    /**
     * Serializes an object and writes formatted JSON to a Writer with default options.
     *
     * @param mapper the ObjectMapper to use for serialization
     * @param value the object to serialize
     * @param writer the Writer to write to
     * @throws IOException if writing fails
     */
    public static void formatObject(ObjectMapper mapper, Object value, Writer writer) throws IOException {
        formatObject(mapper, value, writer, FracturedJsonOptions.recommended());
    }
}
