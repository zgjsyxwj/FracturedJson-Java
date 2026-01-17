package io.github.fracturedjson.core;

import io.github.fracturedjson.parser.Parser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.fracturedjson.core.TestHelpers.testInstancesLineUp;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property alignment tests - ported from Kotlin PropertyAlignmentTest.kt
 */
@DisplayName("Property Alignment")
class PropertyAlignmentTest {

    @Nested
    @DisplayName("Basic Alignment")
    class BasicAlignment {

        @Test
        @DisplayName("Property values aligned")
        void propValuesAligned() throws Exception {
            String input = """
                {
                    "num": 14,
                    "string": "testing property alignment",
                    "arrayWithLongName": [null, null, null]
                }
                """;

            FracturedJsonOptions opts = FracturedJsonOptions.builder()
                .maxPropNamePadding(15)
                .colonBeforePropNamePadding(false)
                .maxInlineComplexity(-1)
                .maxCompactArrayComplexity(-1)
                .jsonEolStyle(EolStyle.Lf)
                .build();

            Parser parser = new Parser(opts);
            Formatter formatter = new Formatter(opts);
            List<JsonItem> items = parser.parse(input);
            String output = formatter.format(items, 0);
            String[] outputLines = output.stripTrailing().split("\n");

            // This object should be expanded with the property values and colons aligned.
            // The array should be expanded as well.
            assertThat(outputLines.length).isEqualTo(9);
            testInstancesLineUp(outputLines, ":");
        }

        @Test
        @DisplayName("Property values aligned but not colons")
        void propValuesAlignedButNotColons() throws Exception {
            String input = """
                {
                    "num": 14,
                    "string": "testing property alignment",
                    "arrayWithLongName": [null, null, null]
                }
                """;

            FracturedJsonOptions opts = FracturedJsonOptions.builder()
                .maxPropNamePadding(15)
                .colonBeforePropNamePadding(true)
                .maxInlineComplexity(-1)
                .maxCompactArrayComplexity(-1)
                .jsonEolStyle(EolStyle.Lf)
                .build();

            Parser parser = new Parser(opts);
            Formatter formatter = new Formatter(opts);
            List<JsonItem> items = parser.parse(input);
            String output = formatter.format(items, 0);
            String[] outputLines = output.stripTrailing().split("\n");

            // This object should be expanded with the property values, but the colons should hug
            // the prop names instead of being aligned.
            assertThat(outputLines.length).isEqualTo(9);
            assertThat(outputLines[1]).contains("\"num\":");
            assertThat(outputLines[2]).contains("\"string\":");
            assertThat(outputLines[3]).contains("\"arrayWithLongName\":");
            assertThat(outputLines[1].indexOf("14")).isEqualTo(outputLines[2].indexOf("\"testing"));
            assertThat(outputLines[1].indexOf("14")).isEqualTo(outputLines[3].indexOf('['));
        }
    }

    @Nested
    @DisplayName("Alignment Limits")
    class AlignmentLimits {

        @Test
        @DisplayName("Don't align prop vals when too much padding required")
        void dontAlignPropValsWhenTooMuchPaddingRequired() throws Exception {
            String input = """
                {
                    "num": 14,
                    "string": "testing property alignment",
                    "arrayWithLongName": [null, null, null]
                }
                """;

            FracturedJsonOptions opts = FracturedJsonOptions.builder()
                .maxPropNamePadding(12)
                .colonBeforePropNamePadding(false)
                .maxInlineComplexity(-1)
                .maxCompactArrayComplexity(-1)
                .jsonEolStyle(EolStyle.Lf)
                .build();

            Parser parser = new Parser(opts);
            Formatter formatter = new Formatter(opts);
            List<JsonItem> items = parser.parse(input);
            String output = formatter.format(items, 0);
            String[] outputLines = output.stripTrailing().split("\n");

            // This object should be expanded but the property values shouldn't be aligned since
            // the length of the prop names differ by more than MaxPropNamePadding.
            assertThat(outputLines.length).isEqualTo(9);
            assertThat(outputLines[1]).contains("\"num\": 14,");
            assertThat(outputLines[2]).contains("\"string\": \"testing");
            assertThat(outputLines[3]).contains("\"arrayWithLongName\": [");
        }

        @Test
        @DisplayName("Don't align when simple value too long")
        void dontAlignWhenSimpleValueTooLong() throws Exception {
            // Note: Uses block comment (/* this is foo */) like the Kotlin original.
            // Block comments allow alignment attempts, but maxTotalLineLength=36 is too short.
            String input = """
                {
                    "foo": /* this is foo */
                        [1, 2, 4],
                    "bar": null,
                    "bazzzz": /* this is baz */ [0]
                }
                """;

            FracturedJsonOptions opts = FracturedJsonOptions.builder()
                .commentPolicy(CommentPolicy.Preserve)
                .colonBeforePropNamePadding(false)
                .maxTotalLineLength(36)
                .jsonEolStyle(EolStyle.Lf)
                .build();

            Parser parser = new Parser(opts);
            Formatter formatter = new Formatter(opts);
            List<JsonItem> items = parser.parse(input);
            String output = formatter.format(items, 0);
            String[] outputLines = output.stripTrailing().split("\n");

            // If we tried to align the properties here, bar's null would exceed the line length
            // due to the padding. FJ should give up on aligning properties in that case.
            assertThat(outputLines.length).isEqualTo(7);
            assertThat(output).contains("\"bar\":");
            assertThat(outputLines[1].indexOf(':')).isNotEqualTo(outputLines[5].indexOf(':'));
        }
    }
}
