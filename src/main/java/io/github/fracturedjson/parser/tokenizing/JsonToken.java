package io.github.fracturedjson.parser.tokenizing;

import io.github.fracturedjson.core.InputPosition;

/**
 * A piece of JSON text that makes sense to treat as a whole thing when analyzing a document's structure.
 * <p>
 * For example, a string is a token, regardless of whether it represents a value or an object key.
 *
 * @param type What sort of JSON thing this is
 * @param text The text that makes up this token from the original input
 * @param inputPosition Location of the start of this token in the input
 */
public record JsonToken(TokenType type, String text, InputPosition inputPosition) {
}
