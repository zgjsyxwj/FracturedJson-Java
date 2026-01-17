package io.github.fracturedjson.formatting;

/**
 * A place where strings are piled up sequentially to eventually make one big string.
 * Or maybe straight to a stream or whatever.
 * <p>
 * All methods return the buffer instance to enable fluent method chaining.
 */
public interface FormattingBuffer {
    /**
     * Add a single string to the buffer.
     *
     * @param value the string to add
     * @return this buffer instance for method chaining
     */
    FormattingBuffer add(String value);

    /**
     * Add multiple strings to the buffer.
     *
     * @param values the strings to add
     * @return this buffer instance for method chaining
     */
    FormattingBuffer add(String... values);

    /**
     * Adds the requested number of spaces to the buffer.
     *
     * @param count the number of spaces to add
     * @return this buffer instance for method chaining
     */
    FormattingBuffer spaces(int count);

    /**
     * Call this only when sending an end-of-line symbol to the buffer.
     * Doing so helps the buffer with extra post-processing, like trimming trailing whitespace.
     *
     * @param eolString the end-of-line string (e.g., "\n" or "\r\n")
     * @return this buffer instance for method chaining
     */
    FormattingBuffer endLine(String eolString);

    /**
     * Call this to let the buffer finish up any work in progress.
     *
     * @return this buffer instance for method chaining
     */
    FormattingBuffer flush();
}
