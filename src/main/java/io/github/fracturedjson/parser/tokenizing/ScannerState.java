package io.github.fracturedjson.parser.tokenizing;

import io.github.fracturedjson.core.FracturedJsonException;
import io.github.fracturedjson.core.InputPosition;

/**
 * Maintains state information during JSON tokenization.
 * <p>
 * This class tracks position data, buffers content, and manages token creation operations
 * as the scanner processes input characters.
 */
class ScannerState {
    /**
     * Buffer for accumulating token characters.
     */
    public final StringBuilder buffer = new StringBuilder();

    /**
     * Current position in the input stream.
     */
    private InputPosition currentPosition = InputPosition.START;

    /**
     * Position where the current token started.
     */
    private InputPosition tokenPosition = InputPosition.START;

    /**
     * Whether any non-whitespace character has been seen since the last newline.
     * Used to detect blank lines.
     */
    private boolean nonWhitespaceSinceLastNewline = false;

    /**
     * Gets the current position in the input stream.
     */
    public InputPosition getCurrentPosition() {
        return currentPosition;
    }

    /**
     * Gets the position where the current token started.
     */
    public InputPosition getTokenPosition() {
        return tokenPosition;
    }

    /**
     * Gets whether any non-whitespace has been seen since the last newline.
     */
    public boolean isNonWhitespaceSinceLastNewline() {
        return nonWhitespaceSinceLastNewline;
    }

    /**
     * Advances the current position by one character.
     *
     * @param isWhitespace whether the character being advanced over is whitespace
     */
    public void advance(boolean isWhitespace) {
        currentPosition = new InputPosition(
            currentPosition.index() + 1,
            currentPosition.row(),
            currentPosition.column() + 1
        );
        if (!isWhitespace) {
            nonWhitespaceSinceLastNewline = true;
        }
    }

    /**
     * Records a newline, updating position and resetting line-tracking state.
     */
    public void newLine() {
        currentPosition = new InputPosition(
            currentPosition.index() + 1,
            currentPosition.row() + 1,
            0
        );
        nonWhitespaceSinceLastNewline = false;
    }

    /**
     * Marks the current position as the start of a new token.
     */
    public void setTokenStart() {
        tokenPosition = currentPosition;
        buffer.setLength(0);
    }

    /**
     * Creates a token from the current buffer contents.
     *
     * @param type the type of token to create
     * @param trimEnd whether to trim trailing whitespace from the token text
     * @return a new JsonToken with the buffer contents
     */
    public JsonToken makeTokenFromBuffer(TokenType type, boolean trimEnd) {
        String text = trimEnd ? buffer.toString().stripTrailing() : buffer.toString();
        return new JsonToken(type, text, tokenPosition);
    }

    /**
     * Creates a token from the current buffer contents without trimming.
     *
     * @param type the type of token to create
     * @return a new JsonToken with the buffer contents
     */
    public JsonToken makeTokenFromBuffer(TokenType type) {
        return makeTokenFromBuffer(type, false);
    }

    /**
     * Creates a token with explicit text.
     *
     * @param type the type of token to create
     * @param text the text content for the token
     * @return a new JsonToken with the specified text
     */
    public JsonToken makeToken(TokenType type, String text) {
        return new JsonToken(type, text, tokenPosition);
    }

    /**
     * Throws a FracturedJsonException with position information.
     *
     * @param message the error message
     * @throws FracturedJsonException always
     */
    public void throwError(String message) throws FracturedJsonException {
        throw FracturedJsonException.create(message, currentPosition);
    }
}
