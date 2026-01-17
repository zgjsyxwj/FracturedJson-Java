package io.github.fracturedjson.core;

/**
 * Structure representing a location in an input stream.
 *
 * @param index Number of characters from the start of the input.
 * @param row Number of newlines since the start of the input (0-based line number).
 * @param column Number of characters since the latest newline.
 */
public record InputPosition(int index, int row, int column) {
    /**
     * Default position at the beginning of input.
     */
    public static final InputPosition START = new InputPosition(0, 0, 0);

    @Override
    public String toString() {
        return "idx=" + index + ", row=" + row + ", col=" + column;
    }
}
