package io.github.fracturedjson.formatting;

/**
 * A FormattingBuffer that accumulates strings in a StringBuilder.
 * <p>
 * This is the most common buffer type, used when you want to get the
 * formatted output as a single string.
 */
public class StringBuilderBuffer implements FormattingBuffer {
    private final StringBuilder buffer = new StringBuilder();

    @Override
    public FormattingBuffer add(String value) {
        buffer.append(value);
        return this;
    }

    @Override
    public FormattingBuffer add(String... values) {
        for (String value : values) {
            buffer.append(value);
        }
        return this;
    }

    @Override
    public FormattingBuffer spaces(int count) {
        buffer.append(" ".repeat(count));
        return this;
    }

    @Override
    public FormattingBuffer endLine(String eolString) {
        trimTrailingWhitespace();
        buffer.append(eolString);
        return this;
    }

    @Override
    public FormattingBuffer flush() {
        trimTrailingWhitespace();
        return this;
    }

    /**
     * Returns the accumulated string content.
     *
     * @return the formatted string
     */
    public String asString() {
        return buffer.toString();
    }

    /**
     * Removes trailing spaces and tabs from the buffer.
     */
    private void trimTrailingWhitespace() {
        int newLength = buffer.length();
        while (newLength > 0) {
            char ch = buffer.charAt(newLength - 1);
            if (ch != ' ' && ch != '\t') {
                break;
            }
            newLength--;
        }
        buffer.setLength(newLength);
    }
}
