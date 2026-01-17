package io.github.fracturedjson.core;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Utility functions to help with unit tests - ported from Kotlin TestHelpers.kt
 */
public final class TestHelpers {
    private TestHelpers() {
        // Utility class
    }

    /**
     * Tests that all instances of a substring in the given lines appear at the same index position.
     * This is used to verify that elements are properly aligned in the formatted output.
     */
    public static void testInstancesLineUp(String[] lines, String substring) {
        long distinctPositions = Arrays.stream(lines)
            .map(line -> line.indexOf(substring))
            .filter(index -> index >= 0)
            .distinct()
            .count();
        assertThat(distinctPositions).isEqualTo(1);
    }

    /**
     * Tests that all instances of a substring in the given lines appear at the same index position.
     */
    public static void testInstancesLineUp(List<String> lines, String substring) {
        testInstancesLineUp(lines.toArray(new String[0]), substring);
    }
}
