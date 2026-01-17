package io.github.fracturedjson.formatting;

/**
 * A do-nothing FormattingBuffer implementation.
 * <p>
 * This follows the Null Object pattern to avoid null reference checks.
 * Useful for scenarios where a buffer is required but no actual output is needed.
 */
public class NullBuffer implements FormattingBuffer {
    /**
     * Singleton instance of NullBuffer.
     */
    public static final NullBuffer INSTANCE = new NullBuffer();

    private NullBuffer() {
        // Private constructor to enforce singleton
    }

    @Override
    public FormattingBuffer add(String value) {
        return this;
    }

    @Override
    public FormattingBuffer add(String... values) {
        return this;
    }

    @Override
    public FormattingBuffer spaces(int count) {
        return this;
    }

    @Override
    public FormattingBuffer endLine(String eolString) {
        return this;
    }

    @Override
    public FormattingBuffer flush() {
        return this;
    }
}
