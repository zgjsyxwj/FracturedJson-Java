package io.github.fracturedjson.jackson;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.fracturedjson.core.JsonItem;
import io.github.fracturedjson.core.JsonItemType;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Converts Jackson JsonNode to FracturedJson JsonItem.
 * <p>
 * This converter enables formatting of JSON data parsed or created with
 * Jackson using FracturedJson's formatting capabilities.
 */
public final class JsonNodeConverter {
    private JsonNodeConverter() {
        // Utility class
    }

    /**
     * Converts a JsonNode to a JsonItem tree.
     *
     * @param node the JsonNode to convert
     * @return a JsonItem representing the node
     */
    public static JsonItem convert(JsonNode node) {
        return convert(node, null);
    }

    /**
     * Converts a JsonNode to a JsonItem tree with a property name.
     *
     * @param node the JsonNode to convert
     * @param name property name (for object properties)
     * @return a JsonItem representing the node
     */
    public static JsonItem convert(JsonNode node, String name) {
        JsonItem item;

        if (node.isNull()) {
            item = convertNull();
        } else if (node.isBoolean()) {
            item = convertBoolean(node);
        } else if (node.isNumber()) {
            item = convertNumber(node);
        } else if (node.isTextual()) {
            item = convertString(node);
        } else if (node.isArray()) {
            item = convertArray((ArrayNode) node);
        } else if (node.isObject()) {
            item = convertObject((ObjectNode) node);
        } else {
            // Fallback for unknown types
            item = convertNull();
        }

        if (name != null) {
            item.setName(name);
        }

        return item;
    }

    private static JsonItem convertNull() {
        JsonItem item = new JsonItem(JsonItemType.Null);
        item.setValue("null");
        item.setComplexity(0);
        return item;
    }

    private static JsonItem convertBoolean(JsonNode node) {
        boolean boolVal = node.booleanValue();
        JsonItem item = new JsonItem(boolVal ? JsonItemType.True : JsonItemType.False);
        item.setValue(String.valueOf(boolVal));
        item.setComplexity(0);
        return item;
    }

    private static JsonItem convertNumber(JsonNode node) {
        JsonItem item = new JsonItem(JsonItemType.Number);
        // Use the text representation to preserve original format
        item.setValue(node.asText());
        item.setComplexity(0);
        return item;
    }

    private static JsonItem convertString(JsonNode node) {
        JsonItem item = new JsonItem(JsonItemType.String);
        // JSON strings need to be quoted
        item.setValue("\"" + escapeString(node.textValue()) + "\"");
        item.setComplexity(0);
        return item;
    }

    private static JsonItem convertArray(ArrayNode node) {
        List<JsonItem> children = new ArrayList<>();
        for (JsonNode element : node) {
            children.add(convert(element));
        }

        JsonItem item = new JsonItem(JsonItemType.Array);
        item.setChildren(children);
        int maxComplexity = children.stream()
            .mapToInt(JsonItem::getComplexity)
            .max()
            .orElse(0);
        item.setComplexity(children.isEmpty() ? 0 : maxComplexity + 1);
        return item;
    }

    private static JsonItem convertObject(ObjectNode node) {
        List<JsonItem> children = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            children.add(convert(entry.getValue(), entry.getKey()));
        }

        JsonItem item = new JsonItem(JsonItemType.Object);
        item.setChildren(children);
        int maxComplexity = children.stream()
            .mapToInt(JsonItem::getComplexity)
            .max()
            .orElse(0);
        item.setComplexity(children.isEmpty() ? 0 : maxComplexity + 1);
        return item;
    }

    private static String escapeString(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
