package io.github.fracturedjson.formatting;

import java.io.IOException;
import java.io.Writer;

/**
 * A FormattingBuffer for writing to a Writer (which will often be backed by a file or network stream).
 * <p>
 * Internally it composes each individual line before pushing those into the writer.
 * This allows for trailing whitespace trimming before each line is written.
 */
public class WriterBuffer implements FormattingBuffer {
    private final Writer writer;
    private final StringBuilder lineBuffer = new StringBuilder();

    /**
     * Creates a new WriterBuffer that writes to the specified Writer.
     *
     * @param writer the Writer to which the formatted content will be written
     */
    public WriterBuffer(Writer writer) {
        this.writer = writer;
    }

    @Override
    public FormattingBuffer add(String value) {
        lineBuffer.append(value);
        return this;
    }

    @Override
    public FormattingBuffer add(String... values) {
        for (String value : values) {
            lineBuffer.append(value);
        }
        return this;
    }

    @Override
    public FormattingBuffer spaces(int count) {
        lineBuffer.append(" ".repeat(count));
        return this;
    }

    @Override
    public FormattingBuffer endLine(String eolString) {
        addLineToWriter(eolString);
        return this;
    }

    @Override
    public FormattingBuffer flush() {
        addLineToWriter("");
        try {
            writer.flush();
        } catch (IOException e) {
            throw new RuntimeException("Error flushing writer", e);
        }
        return this;
    }

    /**
     * Trims trailing whitespace, appends the EOL string, and writes the line to the writer.
     */
    private void addLineToWriter(String eolString) {
        if (lineBuffer.isEmpty() && eolString.isEmpty()) {
            return;
        }

        // Figure out where the end of the line's non-whitespace characters is
        int newLength = lineBuffer.length();
        while (newLength > 0) {
            char ch = lineBuffer.charAt(newLength - 1);
            if (ch != ' ' && ch != '\t') {
                break;
            }
            newLength--;
        }
        lineBuffer.setLength(newLength);
        lineBuffer.append(eolString);

        // Write the line to the Writer
        try {
            writer.write(lineBuffer.toString());
        } catch (IOException e) {
            throw new RuntimeException("Error writing to writer", e);
        }
        lineBuffer.setLength(0);
    }
}
