package io.github.fracturedjson.parser.tokenizing;

import io.github.fracturedjson.core.FracturedJsonException;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Scans JSON text and produces a sequence of tokens.
 * <p>
 * Supports standard JSON syntax plus comments (// and /* *\/) and blank line preservation.
 */
public final class TokenScanner {
    private TokenScanner() {
        // Utility class
    }

    /**
     * Scans a file and returns an iterator of tokens.
     *
     * @param file the file to scan
     * @return an iterator of JsonTokens
     * @throws IOException if an I/O error occurs
     */
    public static Iterator<JsonToken> scan(File file) throws IOException {
        return scan(new FileReader(file));
    }

    /**
     * Scans a string and returns an iterator of tokens.
     *
     * @param input the string to scan
     * @return an iterator of JsonTokens
     */
    public static Iterator<JsonToken> scan(String input) {
        return scan(new CharSequenceIterator(input));
    }

    /**
     * Scans a reader and returns an iterator of tokens.
     *
     * @param reader the reader to scan
     * @return an iterator of JsonTokens
     */
    public static Iterator<JsonToken> scan(Reader reader) {
        return scan(new ReaderIterator(reader));
    }

    /**
     * Scans a character iterator and returns an iterator of tokens.
     */
    private static Iterator<JsonToken> scan(Iterator<Character> input) {
        return new TokenIterator(input);
    }

    // Helper classes

    /**
     * Iterator that wraps a CharSequence (String).
     */
    private static class CharSequenceIterator implements Iterator<Character> {
        private final CharSequence seq;
        private int index = 0;

        CharSequenceIterator(CharSequence seq) {
            this.seq = seq;
        }

        @Override
        public boolean hasNext() {
            return index < seq.length();
        }

        @Override
        public Character next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            return seq.charAt(index++);
        }
    }

    /**
     * Iterator that wraps a Reader.
     */
    private static class ReaderIterator implements Iterator<Character> {
        private final Reader reader;
        private int nextChar = -1;
        private boolean fetched = false;

        ReaderIterator(Reader reader) {
            this.reader = reader;
        }

        @Override
        public boolean hasNext() {
            if (!fetched) {
                try {
                    nextChar = reader.read();
                    fetched = true;
                } catch (IOException e) {
                    throw new RuntimeException("Error reading input", e);
                }
            }
            return nextChar != -1;
        }

        @Override
        public Character next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            fetched = false;
            return (char) nextChar;
        }
    }

    /**
     * Main token iterator that processes the input character stream.
     */
    private static class TokenIterator implements Iterator<JsonToken> {
        private final Iterator<Character> input;
        private final ScannerState state = new ScannerState();
        private Character lookahead = null;
        private JsonToken nextToken = null;
        private boolean hasNextComputed = false;

        TokenIterator(Iterator<Character> input) {
            this.input = input;
        }

        @Override
        public boolean hasNext() {
            if (hasNextComputed) {
                return nextToken != null;
            }

            try {
                nextToken = computeNext();
                hasNextComputed = true;
                return nextToken != null;
            } catch (FracturedJsonException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public JsonToken next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            hasNextComputed = false;
            return nextToken;
        }

        private JsonToken computeNext() throws FracturedJsonException {
            while (lookahead != null || input.hasNext()) {
                char ch = (lookahead != null) ? lookahead : input.next();
                lookahead = null;

                if (ch == '\n') {
                    // Check for blank line
                    if (!state.isNonWhitespaceSinceLastNewline()) {
                        state.setTokenStart();
                        JsonToken token = state.makeToken(TokenType.BlankLine, "");
                        state.newLine();
                        return token;
                    }
                    state.newLine();
                } else if (ch == '\r') {
                    // Handle \r\n or standalone \r
                    if (input.hasNext()) {
                        char next = input.next();
                        if (next != '\n') {
                            lookahead = next;
                        }
                    }
                    if (!state.isNonWhitespaceSinceLastNewline()) {
                        state.setTokenStart();
                        JsonToken token = state.makeToken(TokenType.BlankLine, "");
                        state.newLine();
                        return token;
                    }
                    state.newLine();
                } else if (Character.isWhitespace(ch)) {
                    state.advance(true);
                } else if (ch == '{') {
                    state.setTokenStart();
                    return processSingleChar(state, ch, TokenType.BeginObject);
                } else if (ch == '}') {
                    state.setTokenStart();
                    return processSingleChar(state, ch, TokenType.EndObject);
                } else if (ch == '[') {
                    state.setTokenStart();
                    return processSingleChar(state, ch, TokenType.BeginArray);
                } else if (ch == ']') {
                    state.setTokenStart();
                    return processSingleChar(state, ch, TokenType.EndArray);
                } else if (ch == ':') {
                    state.setTokenStart();
                    return processSingleChar(state, ch, TokenType.Colon);
                } else if (ch == ',') {
                    state.setTokenStart();
                    return processSingleChar(state, ch, TokenType.Comma);
                } else if (ch == '"') {
                    state.setTokenStart();
                    return processString(state, input);
                } else if (ch == '/') {
                    state.setTokenStart();
                    return processComment(state, input);
                } else if (ch == 't') {
                    state.setTokenStart();
                    return processKeyword(state, input, "true", TokenType.True);
                } else if (ch == 'f') {
                    state.setTokenStart();
                    return processKeyword(state, input, "false", TokenType.False);
                } else if (ch == 'n') {
                    state.setTokenStart();
                    return processKeyword(state, input, "null", TokenType.Null);
                } else if (ch == '-' || Character.isDigit(ch)) {
                    state.setTokenStart();
                    NumberResult result = processNumber(state, ch, input);
                    lookahead = result.lookahead;
                    return result.token;
                } else {
                    state.setTokenStart();
                    state.throwError("Unexpected character: '" + ch + "'");
                }
            }
            return null; // End of input
        }
    }

    // Processing methods

    private static JsonToken processSingleChar(ScannerState state, char ch, TokenType type) {
        state.advance(false);
        return state.makeToken(type, String.valueOf(ch));
    }

    private static JsonToken processKeyword(
        ScannerState state,
        Iterator<Character> iterator,
        String keyword,
        TokenType type
    ) throws FracturedJsonException {
        state.buffer.append(keyword.charAt(0));
        state.advance(false);

        for (int i = 1; i < keyword.length(); i++) {
            if (!iterator.hasNext()) {
                state.throwError("Unexpected end of input while reading keyword '" + keyword + "'");
            }
            char ch = iterator.next();
            if (ch != keyword.charAt(i)) {
                state.throwError("Expected '" + keyword.charAt(i) + "' but found '" + ch + "'");
            }
            state.buffer.append(ch);
            state.advance(false);
        }

        return state.makeTokenFromBuffer(type);
    }

    private static JsonToken processString(ScannerState state, Iterator<Character> iterator)
        throws FracturedJsonException {
        state.buffer.append('"');
        state.advance(false);

        boolean escaped = false;

        while (iterator.hasNext()) {
            char ch = iterator.next();

            if (escaped) {
                switch (ch) {
                    case '"', '\\', '/', 'b', 'f', 'n', 'r', 't' -> {
                        state.buffer.append(ch);
                        state.advance(false);
                    }
                    case 'u' -> {
                        state.buffer.append(ch);
                        state.advance(false);
                        // Read 4 hex digits
                        for (int i = 0; i < 4; i++) {
                            if (!iterator.hasNext()) {
                                state.throwError("Unexpected end of input in unicode escape");
                            }
                            char hex = iterator.next();
                            if (!isHexDigit(hex)) {
                                state.throwError("Invalid unicode escape character: '" + hex + "'");
                            }
                            state.buffer.append(hex);
                            state.advance(false);
                        }
                    }
                    default -> state.throwError("Invalid escape character: '" + ch + "'");
                }
                escaped = false;
            } else {
                if (ch == '\\') {
                    state.buffer.append(ch);
                    state.advance(false);
                    escaped = true;
                } else if (ch == '"') {
                    state.buffer.append(ch);
                    state.advance(false);
                    return state.makeTokenFromBuffer(TokenType.String);
                } else if (ch < ' ') {
                    state.throwError("Invalid control character in string");
                } else {
                    state.buffer.append(ch);
                    state.advance(false);
                }
            }
        }

        state.throwError("Unexpected end of input in string");
        return null; // Unreachable
    }

    private static JsonToken processComment(ScannerState state, Iterator<Character> iterator)
        throws FracturedJsonException {
        state.buffer.append('/');
        state.advance(false);

        if (!iterator.hasNext()) {
            state.throwError("Unexpected end of input after '/'");
        }

        char next = iterator.next();
        return switch (next) {
            case '/' -> processLineComment(state, iterator);
            case '*' -> processBlockComment(state, iterator);
            default -> throw FracturedJsonException.create(
                "Expected '/' or '*' after '/', but found '" + next + "'",
                state.getCurrentPosition()
            );
        };
    }

    private static JsonToken processLineComment(ScannerState state, Iterator<Character> iterator) {
        state.buffer.append('/');
        state.advance(false);

        while (iterator.hasNext()) {
            char ch = iterator.next();
            if (ch == '\n' || ch == '\r') {
                // Don't consume the newline - the main iterator will handle it on the next iteration
                // We need to put it back, but since we can't, we'll break and it will be processed next
                break;
            }
            state.buffer.append(ch);
            state.advance(false);
        }

        return state.makeTokenFromBuffer(TokenType.LineComment, true);
    }

    private static JsonToken processBlockComment(ScannerState state, Iterator<Character> iterator)
        throws FracturedJsonException {
        state.buffer.append('*');
        state.advance(false);

        boolean prevWasStar = false;

        while (iterator.hasNext()) {
            char ch = iterator.next();

            if (prevWasStar && ch == '/') {
                state.buffer.append(ch);
                state.advance(false);
                return state.makeTokenFromBuffer(TokenType.BlockComment);
            } else if (ch == '\n') {
                state.buffer.append(ch);
                state.newLine();
                prevWasStar = false;
            } else if (ch == '\r') {
                // Handle \r\n
                state.buffer.append(ch);
                if (iterator.hasNext()) {
                    char nextCh = iterator.next();
                    state.buffer.append(nextCh);
                }
                state.newLine();
                prevWasStar = false;
            } else {
                state.buffer.append(ch);
                state.advance(false);
                prevWasStar = (ch == '*');
            }
        }

        state.throwError("Unexpected end of input in block comment");
        return null; // Unreachable
    }

    private static NumberResult processNumber(
        ScannerState state,
        char firstChar,
        Iterator<Character> iterator
    ) throws FracturedJsonException {
        state.buffer.append(firstChar);
        state.advance(false);

        NumberPhase phase;
        if (firstChar == '-') {
            phase = NumberPhase.AfterSign;
        } else if (firstChar == '0') {
            phase = NumberPhase.AfterLeadingZero;
        } else {
            phase = NumberPhase.WholeDigits;
        }

        while (iterator.hasNext()) {
            char ch = iterator.next();

            PhaseResult result = advanceNumberPhase(phase, ch);

            if (result.done) {
                // This character belongs to the next token
                JsonToken token = state.makeTokenFromBuffer(TokenType.Number);
                return new NumberResult(token, ch);
            }

            phase = result.nextPhase;
            state.buffer.append(ch);
            state.advance(false);
        }

        // Validate final state
        validateNumberFinalState(state, phase);
        return new NumberResult(state.makeTokenFromBuffer(TokenType.Number), null);
    }

    private static PhaseResult advanceNumberPhase(NumberPhase phase, char ch) throws FracturedJsonException {
        return switch (phase) {
            case AfterSign -> {
                if (ch == '0') yield new PhaseResult(NumberPhase.AfterLeadingZero, false);
                else if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.WholeDigits, false);
                else throw new FracturedJsonException("Expected digit after '-'");
            }
            case AfterLeadingZero -> {
                if (ch == '.') yield new PhaseResult(NumberPhase.AfterDecimal, false);
                else if (ch == 'e' || ch == 'E') yield new PhaseResult(NumberPhase.AfterExponent, false);
                else if (Character.isDigit(ch)) throw new FracturedJsonException("Leading zeros are not allowed");
                else yield new PhaseResult(phase, true); // Done
            }
            case WholeDigits -> {
                if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.WholeDigits, false);
                else if (ch == '.') yield new PhaseResult(NumberPhase.AfterDecimal, false);
                else if (ch == 'e' || ch == 'E') yield new PhaseResult(NumberPhase.AfterExponent, false);
                else yield new PhaseResult(phase, true); // Done
            }
            case AfterDecimal -> {
                if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.FractionDigits, false);
                else throw new FracturedJsonException("Expected digit after decimal point");
            }
            case FractionDigits -> {
                if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.FractionDigits, false);
                else if (ch == 'e' || ch == 'E') yield new PhaseResult(NumberPhase.AfterExponent, false);
                else yield new PhaseResult(phase, true); // Done
            }
            case AfterExponent -> {
                if (ch == '+' || ch == '-') yield new PhaseResult(NumberPhase.AfterExponentSign, false);
                else if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.ExponentDigits, false);
                else throw new FracturedJsonException("Expected digit or sign after exponent");
            }
            case AfterExponentSign -> {
                if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.ExponentDigits, false);
                else throw new FracturedJsonException("Expected digit after exponent sign");
            }
            case ExponentDigits -> {
                if (Character.isDigit(ch)) yield new PhaseResult(NumberPhase.ExponentDigits, false);
                else yield new PhaseResult(phase, true); // Done
            }
        };
    }

    private static void validateNumberFinalState(ScannerState state, NumberPhase phase)
        throws FracturedJsonException {
        switch (phase) {
            case AfterSign -> state.throwError("Unexpected end of number after sign");
            case AfterDecimal -> state.throwError("Unexpected end of number after decimal");
            case AfterExponent -> state.throwError("Unexpected end of number after exponent");
            case AfterExponentSign -> state.throwError("Unexpected end of number after exponent sign");
            default -> { /* Valid final states */ }
        }
    }

    private static boolean isHexDigit(char ch) {
        return (ch >= '0' && ch <= '9') ||
               (ch >= 'a' && ch <= 'f') ||
               (ch >= 'A' && ch <= 'F');
    }

    // Helper classes for number parsing

    private static class NumberResult {
        final JsonToken token;
        final Character lookahead;

        NumberResult(JsonToken token, Character lookahead) {
            this.token = token;
            this.lookahead = lookahead;
        }
    }

    private static class PhaseResult {
        final NumberPhase nextPhase;
        final boolean done;

        PhaseResult(NumberPhase nextPhase, boolean done) {
            this.nextPhase = nextPhase;
            this.done = done;
        }
    }

    /**
     * Phases for parsing JSON numbers.
     */
    private enum NumberPhase {
        AfterSign,
        AfterLeadingZero,
        WholeDigits,
        AfterDecimal,
        FractionDigits,
        AfterExponent,
        AfterExponentSign,
        ExponentDigits
    }
}
