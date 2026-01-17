package io.github.fracturedjson.jackson;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.core.JsonItem;
import io.github.fracturedjson.core.JsonItemType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JsonNodeConverter")
class JsonNodeConverterTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Conversion")
    class Conversion {

        @Test
        void shouldConvertNull() {
            JsonNode node = mapper.nullNode();
            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.Null);
        }

        @Test
        void shouldConvertBooleanTrue() {
            JsonNode node = mapper.valueToTree(true);
            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.True);
        }

        @Test
        void shouldConvertBooleanFalse() {
            JsonNode node = mapper.valueToTree(false);
            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.False);
        }

        @Test
        void shouldConvertInteger() {
            JsonNode node = mapper.valueToTree(42);
            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.Number);
            assertThat(item.getValue()).isEqualTo("42");
        }

        @Test
        void shouldConvertDecimal() {
            JsonNode node = mapper.valueToTree(3.14);
            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.Number);
        }

        @Test
        void shouldConvertString() {
            JsonNode node = mapper.valueToTree("hello");
            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.String);
            assertThat(item.getValue()).contains("hello");
        }

        @Test
        void shouldConvertArray() {
            var node = mapper.createArrayNode();
            node.add(1);
            node.add(2);
            node.add(3);

            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.Array);
            assertThat(item.getChildren()).hasSize(3);
        }

        @Test
        void shouldConvertObject() {
            var node = mapper.createObjectNode();
            node.put("name", "John");
            node.put("age", 30);

            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getType()).isEqualTo(JsonItemType.Object);
            assertThat(item.getChildren()).hasSize(2);
        }

        @Test
        void shouldConvertWithPropertyName() {
            JsonNode node = mapper.valueToTree("value");
            JsonItem item = JsonNodeConverter.convert(node, "key");
            assertThat(item.getName()).isEqualTo("key");
        }
    }

    @Nested
    @DisplayName("JacksonFormatter API")
    class JacksonFormatterAPI {

        @Test
        void shouldFormatJsonNode() {
            var node = mapper.createObjectNode();
            node.put("key", "value");

            String result = JacksonFormatter.format(node);
            assertThat(result).contains("\"key\"");
            assertThat(result).contains("\"value\"");
        }

        @Test
        void shouldFormatWithCustomOptions() {
            var node = mapper.createArrayNode();
            node.add(1);
            node.add(2);
            node.add(3);

            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .simpleBracketPadding(false)
                .build();
            String result = JacksonFormatter.format(node, options);
            assertThat(result).isEqualTo("[1, 2, 3]");
        }

        @Test
        void shouldMinifyJsonNode() {
            var node = mapper.createObjectNode();
            node.put("name", "John");
            node.put("age", 30);

            String result = JacksonFormatter.minify(node);
            assertThat(result).doesNotContain(" ");
            assertThat(result).doesNotContain("\n");
        }

        @Test
        void shouldFormatJsonViaObjectMapper() throws Exception {
            String json = "{\"name\":\"John\",\"age\":30}";
            String result = JacksonFormatter.formatJson(mapper, json);
            assertThat(result).contains("\"name\"");
        }

        @Test
        void shouldSerializeAndFormatObject() {
            record Person(String name, int age) {}
            Person person = new Person("John", 30);

            String result = JacksonFormatter.formatObject(mapper, person);
            assertThat(result).contains("\"name\"");
            assertThat(result).contains("\"John\"");
        }
    }

    @Nested
    @DisplayName("Complex structures")
    class ComplexStructures {

        @Test
        void shouldHandleNestedStructures() {
            var node = mapper.createObjectNode();
            var person = node.putObject("person");
            person.put("name", "John");
            var addresses = person.putArray("addresses");
            addresses.addObject().put("city", "NYC");
            addresses.addObject().put("city", "LA");

            JsonItem item = JsonNodeConverter.convert(node);
            assertThat(item.getComplexity()).isGreaterThan(1);
        }

        @Test
        void shouldFormatDeeplyNestedStructure() {
            var node = mapper.createObjectNode();
            var level1 = node.putObject("level1");
            var level2 = level1.putObject("level2");
            var level3 = level2.putObject("level3");
            level3.put("value", 42);

            String result = JacksonFormatter.format(node);
            assertThat(result).contains("level1");
            assertThat(result).contains("level2");
            assertThat(result).contains("level3");
            assertThat(result).contains("42");
        }
    }
}
