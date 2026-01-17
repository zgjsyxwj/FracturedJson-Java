package io.github.fracturedjson.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Formatter")
class FormatterTest {

    private final Formatter formatter = new Formatter();

    @Nested
    @DisplayName("Primitive values")
    class PrimitiveValues {

        @Test
        void shouldFormatNullValue() {
            JsonItem item = JsonItem.nullItem();
            String result = formatter.format(item);
            assertThat(result).isEqualTo("null");
        }

        @Test
        void shouldFormatTrueValue() {
            JsonItem item = JsonItem.booleanItem(true);
            String result = formatter.format(item);
            assertThat(result).isEqualTo("true");
        }

        @Test
        void shouldFormatFalseValue() {
            JsonItem item = JsonItem.booleanItem(false);
            String result = formatter.format(item);
            assertThat(result).isEqualTo("false");
        }

        @Test
        void shouldFormatStringValue() {
            JsonItem item = JsonItem.stringItem("hello world");
            String result = formatter.format(item);
            assertThat(result).isEqualTo("\"hello world\"");
        }

        @Test
        void shouldFormatNumberValue() {
            JsonItem item = JsonItem.numberItem(42);
            String result = formatter.format(item);
            assertThat(result).isEqualTo("42");
        }

        @Test
        void shouldFormatDecimalNumber() {
            JsonItem item = JsonItem.numberItem(3.14159);
            String result = formatter.format(item);
            assertThat(result).isEqualTo("3.14159");
        }
    }

    @Nested
    @DisplayName("Arrays")
    class Arrays {

        @Test
        void shouldFormatEmptyArray() {
            JsonItem item = JsonItem.arrayItem(List.of());
            String result = formatter.format(item);
            assertThat(result).isEqualTo("[]");
        }

        @Test
        void shouldFormatSimpleArrayInline() {
            JsonItem item = JsonItem.arrayItem(List.of(
                JsonItem.numberItem(1),
                JsonItem.numberItem(2),
                JsonItem.numberItem(3)
            ));
            String result = formatter.format(item);
            assertThat(result).isEqualTo("[1, 2, 3]");
        }

        @Test
        void shouldFormatNestedArray() {
            JsonItem inner = JsonItem.arrayItem(List.of(
                JsonItem.numberItem(1),
                JsonItem.numberItem(2)
            ));
            JsonItem item = JsonItem.arrayItem(List.of(inner));
            String result = formatter.format(item);
            assertThat(result).contains("[");
            assertThat(result).contains("]");
        }
    }

    @Nested
    @DisplayName("Objects")
    class Objects {

        @Test
        void shouldFormatEmptyObject() {
            JsonItem item = JsonItem.objectItem(List.of());
            String result = formatter.format(item);
            assertThat(result).isEqualTo("{}");
        }

        @Test
        void shouldFormatSimpleObjectInline() {
            JsonItem child = JsonItem.stringItem("value");
            child.setName("key");
            JsonItem item = JsonItem.objectItem(List.of(child));
            String result = formatter.format(item);
            assertThat(result).contains("\"key\"");
            assertThat(result).contains("\"value\"");
        }

        @Test
        void shouldFormatObjectWithMultipleProperties() {
            JsonItem name = JsonItem.stringItem("John");
            name.setName("name");
            JsonItem age = JsonItem.numberItem(30);
            age.setName("age");
            JsonItem item = JsonItem.objectItem(List.of(name, age));
            String result = formatter.format(item);
            assertThat(result).contains("\"name\"");
            assertThat(result).contains("\"John\"");
            assertThat(result).contains("\"age\"");
            assertThat(result).contains("30");
        }
    }

    @Nested
    @DisplayName("Options")
    class FormatterOptions {

        @Test
        void shouldRespectIndentSpacesOption() {
            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .indentSpaces(2)
                .maxInlineComplexity(0)  // Force expansion
                .build();
            Formatter localFormatter = new Formatter(options);

            JsonItem child1 = JsonItem.stringItem("value");
            child1.setName("key");
            JsonItem child2 = JsonItem.stringItem("value");
            child2.setName("key");
            JsonItem item = JsonItem.objectItem(List.of(child1, child2));

            String result = localFormatter.format(item);

            assertThat(result).contains("  "); // 2 spaces indentation
        }

        @Test
        void shouldRespectMaxTotalLineLengthOption() {
            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .maxTotalLineLength(40)
                .build();
            Formatter localFormatter = new Formatter(options);

            List<JsonItem> children = IntStream.rangeClosed(1, 10)
                .mapToObj(JsonItem::numberItem)
                .toList();
            JsonItem item = JsonItem.arrayItem(children);

            String result = localFormatter.format(item);
            // Should wrap to multiple lines when line is too long
            String[] lines = result.split("\n");
            for (String line : lines) {
                assertThat(line.length()).isLessThanOrEqualTo(40);
            }
        }
    }

    @Nested
    @DisplayName("Minification")
    class Minification {

        @Test
        void shouldMinifySimpleObject() {
            JsonItem name = JsonItem.stringItem("John");
            name.setName("name");
            JsonItem age = JsonItem.numberItem(30);
            age.setName("age");
            JsonItem item = JsonItem.objectItem(List.of(name, age));

            String result = formatter.minify(List.of(item));
            assertThat(result).doesNotContain(" ");
            assertThat(result).doesNotContain("\n");
        }

        @Test
        void shouldMinifyNestedStructure() {
            JsonItem inner = JsonItem.arrayItem(List.of(
                JsonItem.numberItem(1),
                JsonItem.numberItem(2)
            ));
            inner.setName("numbers");
            JsonItem item = JsonItem.objectItem(List.of(inner));

            String result = formatter.minify(List.of(item));
            assertThat(result).isEqualTo("{\"numbers\":[1,2]}");
        }
    }
}
