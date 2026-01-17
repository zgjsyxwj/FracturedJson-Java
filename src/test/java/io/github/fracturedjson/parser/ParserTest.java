package io.github.fracturedjson.parser;

import io.github.fracturedjson.core.CommentPolicy;
import io.github.fracturedjson.core.FracturedJsonException;
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.core.JsonItem;
import io.github.fracturedjson.core.JsonItemType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Parser")
class ParserTest {

    private final Parser parser = new Parser();

    @Nested
    @DisplayName("Primitive values")
    class PrimitiveValues {

        @Test
        void shouldParseNull() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("null");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Null);
            assertThat(result.get(0).getValue()).isEqualTo("null");
        }

        @Test
        void shouldParseTrue() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("true");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.True);
            assertThat(result.get(0).getValue()).isEqualTo("true");
        }

        @Test
        void shouldParseFalse() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("false");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.False);
            assertThat(result.get(0).getValue()).isEqualTo("false");
        }

        @Test
        void shouldParseInteger() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("42");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Number);
            assertThat(result.get(0).getValue()).isEqualTo("42");
        }

        @Test
        void shouldParseNegativeNumber() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("-123");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Number);
            assertThat(result.get(0).getValue()).isEqualTo("-123");
        }

        @Test
        void shouldParseDecimalNumber() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("3.14159");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Number);
            assertThat(result.get(0).getValue()).isEqualTo("3.14159");
        }

        @Test
        void shouldParseScientificNotation() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("1.5e10");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Number);
            assertThat(result.get(0).getValue()).isEqualTo("1.5e10");
        }

        @Test
        void shouldParseString() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("\"hello world\"");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.String);
            assertThat(result.get(0).getValue()).isEqualTo("\"hello world\"");
        }

        @Test
        void shouldParseStringWithEscapeSequences() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("\"line1\\nline2\"");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.String);
        }
    }

    @Nested
    @DisplayName("Arrays")
    class Arrays {

        @Test
        void shouldParseEmptyArray() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("[]");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Array);
            assertThat(result.get(0).getChildren()).isEmpty();
        }

        @Test
        void shouldParseArrayWithSingleElement() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("[1]");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Array);
            assertThat(result.get(0).getChildren()).hasSize(1);
            assertThat(result.get(0).getChildren().get(0).getType()).isEqualTo(JsonItemType.Number);
        }

        @Test
        void shouldParseArrayWithMultipleElements() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("[1, 2, 3]");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getChildren()).hasSize(3);
        }

        @Test
        void shouldParseNestedArrays() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("[[1, 2], [3, 4]]");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getChildren()).hasSize(2);
            assertThat(result.get(0).getChildren().get(0).getType()).isEqualTo(JsonItemType.Array);
            assertThat(result.get(0).getChildren().get(0).getChildren()).hasSize(2);
        }

        @Test
        void shouldParseArrayWithTrailingCommaWhenAllowed() throws FracturedJsonException {
            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .allowTrailingCommas(true)
                .build();
            Parser localParser = new Parser(options);
            List<JsonItem> result = localParser.parse("[1, 2, 3,]");
            assertThat(result.get(0).getChildren()).hasSize(3);
        }

        @Test
        void shouldRejectTrailingCommaByDefault() {
            assertThatThrownBy(() -> parser.parse("[1, 2,]"))
                .isInstanceOf(FracturedJsonException.class);
        }
    }

    @Nested
    @DisplayName("Objects")
    class Objects {

        @Test
        void shouldParseEmptyObject() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("{}");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Object);
            assertThat(result.get(0).getChildren()).isEmpty();
        }

        @Test
        void shouldParseObjectWithSingleProperty() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("{\"key\": \"value\"}");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getChildren()).hasSize(1);
            assertThat(result.get(0).getChildren().get(0).getName()).isEqualTo("key");
        }

        @Test
        void shouldParseObjectWithMultipleProperties() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("{\"name\": \"John\", \"age\": 30}");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getChildren()).hasSize(2);
        }

        @Test
        void shouldParseNestedObjects() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("{\"person\": {\"name\": \"John\"}}");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getChildren().get(0).getType()).isEqualTo(JsonItemType.Object);
            assertThat(result.get(0).getChildren().get(0).getName()).isEqualTo("person");
        }
    }

    @Nested
    @DisplayName("Comments")
    class Comments {

        @Test
        void shouldRejectCommentsByDefault() {
            assertThatThrownBy(() -> parser.parse("// comment\n{}"))
                .isInstanceOf(FracturedJsonException.class);
        }

        @Test
        void shouldPreserveLineCommentsWhenConfigured() throws FracturedJsonException {
            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .commentPolicy(CommentPolicy.Preserve)
                .build();
            Parser localParser = new Parser(options);
            List<JsonItem> result = localParser.parse("// comment\n{}");
            assertThat(result).isNotEmpty();
        }

        @Test
        void shouldRemoveCommentsWhenConfigured() throws FracturedJsonException {
            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .commentPolicy(CommentPolicy.Remove)
                .build();
            Parser localParser = new Parser(options);
            List<JsonItem> result = localParser.parse("// comment\n{}");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Object);
        }

        @Test
        void shouldHandleBlockComments() throws FracturedJsonException {
            FracturedJsonOptions options = FracturedJsonOptions.builder()
                .commentPolicy(CommentPolicy.Remove)
                .build();
            Parser localParser = new Parser(options);
            List<JsonItem> result = localParser.parse("/* comment */ {}");
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getType()).isEqualTo(JsonItemType.Object);
        }
    }

    @Nested
    @DisplayName("Complex structures")
    class ComplexStructures {

        @Test
        void shouldParseMixedArray() throws FracturedJsonException {
            List<JsonItem> result = parser.parse("[1, \"two\", true, null, {\"key\": \"value\"}]");
            assertThat(result.get(0).getChildren()).hasSize(5);
            assertThat(result.get(0).getChildren().get(0).getType()).isEqualTo(JsonItemType.Number);
            assertThat(result.get(0).getChildren().get(1).getType()).isEqualTo(JsonItemType.String);
            assertThat(result.get(0).getChildren().get(2).getType()).isEqualTo(JsonItemType.True);
            assertThat(result.get(0).getChildren().get(3).getType()).isEqualTo(JsonItemType.Null);
            assertThat(result.get(0).getChildren().get(4).getType()).isEqualTo(JsonItemType.Object);
        }

        @Test
        void shouldParseDeeplyNestedStructure() throws FracturedJsonException {
            String json = "{\"a\": {\"b\": {\"c\": {\"d\": 1}}}}";
            List<JsonItem> result = parser.parse(json);
            JsonItem current = result.get(0);
            for (int depth = 0; depth < 4; depth++) {
                assertThat(current.getType()).isEqualTo(JsonItemType.Object);
                if (!current.getChildren().isEmpty()) {
                    current = current.getChildren().get(0);
                }
            }
        }
    }
}
