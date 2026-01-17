package io.github.fracturedjson.parser;

import io.github.fracturedjson.core.*;
import io.github.fracturedjson.parser.tokenizing.JsonToken;
import io.github.fracturedjson.parser.tokenizing.TokenScanner;
import io.github.fracturedjson.parser.tokenizing.TokenType;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Parses JSON text (with optional comments) into a tree of JsonItem objects.
 * <p>
 * This parser supports:
 * <ul>
 * <li>Standard JSON syntax</li>
 * <li>Line comments (//)</li>
 * <li>Block comments (/* *\/)</li>
 * <li>Blank line preservation</li>
 * <li>Trailing commas (when enabled)</li>
 * </ul>
 */
public class Parser {
    private FracturedJsonOptions options;

    /**
     * Creates a new Parser with default options.
     */
    public Parser() {
        this(FracturedJsonOptions.recommended());
    }

    /**
     * Creates a new Parser with the specified options.
     *
     * @param options configuration options for parsing behavior
     */
    public Parser(FracturedJsonOptions options) {
        this.options = options;
    }

    /**
     * Gets the current parsing options.
     */
    public FracturedJsonOptions getOptions() {
        return options;
    }

    /**
     * Sets the parsing options.
     */
    public void setOptions(FracturedJsonOptions options) {
        this.options = options;
    }

    /**
     * Parses JSON from a file.
     *
     * @param file the file to parse
     * @return list of top-level JsonItems
     * @throws IOException if an I/O error occurs
     * @throws FracturedJsonException if parsing fails
     */
    public List<JsonItem> parse(File file) throws IOException, FracturedJsonException {
        return parseTopLevel(TokenScanner.scan(file));
    }

    /**
     * Parses JSON from a string.
     *
     * @param input the JSON string to parse
     * @return list of top-level JsonItems
     * @throws FracturedJsonException if parsing fails
     */
    public List<JsonItem> parse(String input) throws FracturedJsonException {
        return parseTopLevel(TokenScanner.scan(input));
    }

    /**
     * Parses JSON from a Reader.
     *
     * @param reader the reader to parse from
     * @return list of top-level JsonItems
     * @throws FracturedJsonException if parsing fails
     */
    public List<JsonItem> parse(Reader reader) throws FracturedJsonException {
        return parseTopLevel(TokenScanner.scan(reader));
    }

    /**
     * Parses top-level items from an iterator of tokens.
     */
    private List<JsonItem> parseTopLevel(Iterator<JsonToken> tokens) throws FracturedJsonException {
        List<JsonItem> result = new ArrayList<>();
        List<JsonItem> unplacedComments = new ArrayList<>();

        while (tokens.hasNext()) {
            JsonToken token = tokens.next();

            switch (token.type()) {
                case BlankLine -> {
                    if (options.isPreserveBlankLines()) {
                        result.add(createBlankLine(token));
                    }
                }
                case LineComment, BlockComment -> handleComment(token, result, unplacedComments);
                case BeginArray -> {
                    JsonItem item = parseArray(tokens, token.inputPosition());
                    attachPrefixComments(item, unplacedComments);
                    result.add(item);
                }
                case BeginObject -> {
                    JsonItem item = parseObject(tokens, token.inputPosition());
                    attachPrefixComments(item, unplacedComments);
                    result.add(item);
                }
                default -> {
                    JsonItem item = parseSimple(token);
                    attachPrefixComments(item, unplacedComments);
                    result.add(item);
                }
            }
        }

        // Add any remaining unplaced comments
        result.addAll(unplacedComments);

        return result;
    }

    private JsonItem parseArray(Iterator<JsonToken> iterator, InputPosition startPosition)
        throws FracturedJsonException {
        JsonItem item = new JsonItem(JsonItemType.Array);
        item.setInputPosition(startPosition);
        List<JsonItem> children = new ArrayList<>();
        List<JsonItem> unplacedComments = new ArrayList<>();
        CommaStatus commaStatus = CommaStatus.EmptyCollection;
        int maxComplexity = 0;

        while (iterator.hasNext()) {
            JsonToken token = iterator.next();

            switch (token.type()) {
                case EndArray -> {
                    if (commaStatus == CommaStatus.CommaSeen && !options.isAllowTrailingCommas()) {
                        throw FracturedJsonException.create("Trailing comma not allowed", token.inputPosition());
                    }
                    // Add remaining comments
                    children.addAll(unplacedComments);
                    item.setChildren(children);
                    item.setComplexity(maxComplexity + 1);
                    return item;
                }
                case Comma -> {
                    if (commaStatus != CommaStatus.ElementSeen) {
                        throw FracturedJsonException.create("Unexpected comma", token.inputPosition());
                    }
                    commaStatus = CommaStatus.CommaSeen;
                }
                case BlankLine -> {
                    if (options.isPreserveBlankLines()) {
                        children.add(createBlankLine(token));
                    }
                }
                case LineComment, BlockComment -> handleCommentInContainer(token, children, unplacedComments);
                default -> {
                    if (commaStatus == CommaStatus.ElementSeen) {
                        throw FracturedJsonException.create("Expected comma or end of array", token.inputPosition());
                    }
                    JsonItem child = parseItem(token, iterator);
                    attachPrefixComments(child, unplacedComments);
                    children.add(child);
                    maxComplexity = Math.max(maxComplexity, child.getComplexity());
                    commaStatus = CommaStatus.ElementSeen;
                }
            }
        }

        throw FracturedJsonException.create("Unexpected end of input in array", startPosition);
    }

    private JsonItem parseObject(Iterator<JsonToken> iterator, InputPosition startPosition)
        throws FracturedJsonException {
        JsonItem item = new JsonItem(JsonItemType.Object);
        item.setInputPosition(startPosition);
        List<JsonItem> children = new ArrayList<>();
        List<JsonItem> unplacedComments = new ArrayList<>();
        ObjectPhase phase = ObjectPhase.BeforePropName;
        String currentPropName = "";
        InputPosition currentPropPosition = InputPosition.START;
        List<JsonItem> middleComments = new ArrayList<>();
        int maxComplexity = 0;

        while (iterator.hasNext()) {
            JsonToken token = iterator.next();

            switch (token.type()) {
                case EndObject -> {
                    if (phase == ObjectPhase.AfterComma && !options.isAllowTrailingCommas()) {
                        throw FracturedJsonException.create("Trailing comma not allowed", token.inputPosition());
                    }
                    if (phase == ObjectPhase.AfterPropName || phase == ObjectPhase.AfterColon) {
                        throw FracturedJsonException.create("Unexpected end of object", token.inputPosition());
                    }
                    children.addAll(unplacedComments);
                    item.setChildren(children);
                    item.setComplexity(maxComplexity + 1);
                    return item;
                }
                case Comma -> {
                    if (phase != ObjectPhase.AfterPropValue) {
                        throw FracturedJsonException.create("Unexpected comma", token.inputPosition());
                    }
                    phase = ObjectPhase.AfterComma;
                }
                case Colon -> {
                    if (phase != ObjectPhase.AfterPropName) {
                        throw FracturedJsonException.create("Unexpected colon", token.inputPosition());
                    }
                    phase = ObjectPhase.AfterColon;
                }
                case String -> {
                    switch (phase) {
                        case BeforePropName, AfterComma -> {
                            currentPropName = extractStringContent(token.text());
                            currentPropPosition = token.inputPosition();
                            middleComments.clear();
                            phase = ObjectPhase.AfterPropName;
                        }
                        case AfterColon -> {
                            JsonItem child = parseSimple(token);
                            child.setName(currentPropName);
                            child.setInputPosition(currentPropPosition);
                            attachPrefixComments(child, unplacedComments);
                            attachMiddleComments(child, middleComments, token.inputPosition().row());
                            children.add(child);
                            maxComplexity = Math.max(maxComplexity, child.getComplexity());
                            phase = ObjectPhase.AfterPropValue;
                        }
                        default -> throw FracturedJsonException.create("Unexpected string", token.inputPosition());
                    }
                }
                case BlankLine -> {
                    if (options.isPreserveBlankLines()) {
                        children.add(createBlankLine(token));
                    }
                }
                case LineComment, BlockComment -> {
                    if (phase == ObjectPhase.AfterPropName || phase == ObjectPhase.AfterColon) {
                        if (options.getCommentPolicy() == CommentPolicy.Preserve) {
                            middleComments.add(createComment(token));
                        }
                    } else {
                        handleCommentInContainer(token, children, unplacedComments);
                    }
                }
                default -> {
                    if (phase != ObjectPhase.AfterColon) {
                        throw FracturedJsonException.create("Expected property name", token.inputPosition());
                    }
                    JsonItem child = parseItem(token, iterator);
                    child.setName(currentPropName);
                    child.setInputPosition(currentPropPosition);
                    attachPrefixComments(child, unplacedComments);
                    attachMiddleComments(child, middleComments, token.inputPosition().row());
                    children.add(child);
                    maxComplexity = Math.max(maxComplexity, child.getComplexity());
                    phase = ObjectPhase.AfterPropValue;
                }
            }
        }

        throw FracturedJsonException.create("Unexpected end of input in object", startPosition);
    }

    private JsonItem parseItem(JsonToken token, Iterator<JsonToken> iterator) throws FracturedJsonException {
        return switch (token.type()) {
            case BeginArray -> parseArray(iterator, token.inputPosition());
            case BeginObject -> parseObject(iterator, token.inputPosition());
            default -> parseSimple(token);
        };
    }

    private JsonItem parseSimple(JsonToken token) throws FracturedJsonException {
        JsonItem item = new JsonItem();
        item.setInputPosition(token.inputPosition());

        switch (token.type()) {
            case Null -> {
                item.setType(JsonItemType.Null);
                item.setValue("null");
            }
            case True -> {
                item.setType(JsonItemType.True);
                item.setValue("true");
            }
            case False -> {
                item.setType(JsonItemType.False);
                item.setValue("false");
            }
            case Number -> {
                item.setType(JsonItemType.Number);
                item.setValue(token.text());
            }
            case String -> {
                item.setType(JsonItemType.String);
                item.setValue(token.text());
            }
            default -> throw FracturedJsonException.create(
                "Unexpected token type: " + token.type(), token.inputPosition()
            );
        }

        item.setComplexity(0);
        return item;
    }

    private void handleComment(
        JsonToken token,
        List<JsonItem> items,
        List<JsonItem> unplacedComments
    ) throws FracturedJsonException {
        switch (options.getCommentPolicy()) {
            case TreatAsError -> throw FracturedJsonException.create(
                "Comments are not allowed", token.inputPosition()
            );
            case Remove -> {
                // Ignore
            }
            case Preserve -> {
                JsonItem comment = createComment(token);
                // Try to attach to previous item if on same line
                if (!items.isEmpty() && token.type() == TokenType.LineComment) {
                    JsonItem lastItem = items.get(items.size() - 1);
                    if (canAttachPostfix(lastItem, token)) {
                        lastItem.setPostfixComment(token.text());
                        lastItem.setPostCommentLineStyle(true);
                        return;
                    }
                }
                unplacedComments.add(comment);
            }
        }
    }

    private void handleCommentInContainer(
        JsonToken token,
        List<JsonItem> children,
        List<JsonItem> unplacedComments
    ) throws FracturedJsonException {
        switch (options.getCommentPolicy()) {
            case TreatAsError -> throw FracturedJsonException.create(
                "Comments are not allowed", token.inputPosition()
            );
            case Remove -> {
                // Ignore
            }
            case Preserve -> {
                JsonItem comment = createComment(token);
                // Try to attach to previous item if on same line
                if (!children.isEmpty() && token.type() == TokenType.LineComment) {
                    JsonItem lastChild = children.get(children.size() - 1);
                    JsonItemType lastType = lastChild.getType();
                    if (canAttachPostfix(lastChild, token) &&
                        lastType != JsonItemType.BlankLine &&
                        lastType != JsonItemType.LineComment &&
                        lastType != JsonItemType.BlockComment) {
                        lastChild.setPostfixComment(token.text());
                        lastChild.setPostCommentLineStyle(true);
                        return;
                    }
                }
                unplacedComments.add(comment);
            }
        }
    }

    private JsonItem createComment(JsonToken token) {
        JsonItemType type = token.type() == TokenType.LineComment ?
                           JsonItemType.LineComment : JsonItemType.BlockComment;
        JsonItem item = new JsonItem(type);
        item.setInputPosition(token.inputPosition());
        item.setValue(token.text());
        return item;
    }

    private JsonItem createBlankLine(JsonToken token) {
        JsonItem item = new JsonItem(JsonItemType.BlankLine);
        item.setInputPosition(token.inputPosition());
        return item;
    }

    private void attachPrefixComments(JsonItem item, List<JsonItem> unplacedComments) {
        if (unplacedComments.isEmpty()) {
            return;
        }

        // Combine unplaced comments into prefix
        StringBuilder prefix = new StringBuilder();
        for (JsonItem comment : unplacedComments) {
            if (prefix.length() > 0) {
                prefix.append(" ");
            }
            prefix.append(comment.getValue());
        }
        item.setPrefixComment(prefix.toString());
        unplacedComments.clear();
    }

    private void attachMiddleComments(JsonItem item, List<JsonItem> middleComments, int valueRow) {
        if (middleComments.isEmpty()) {
            return;
        }

        StringBuilder middle = new StringBuilder();
        for (JsonItem comment : middleComments) {
            if (middle.length() > 0) {
                middle.append(" ");
            }
            middle.append(comment.getValue());
        }
        item.setMiddleComment(middle.toString());

        // Track if any middle comment is a line comment (which forces full expansion)
        boolean isLineStyle = middleComments.stream()
            .anyMatch(c -> c.getType() == JsonItemType.LineComment);
        item.setMiddleCommentLineStyle(isLineStyle);

        // middleCommentHasNewline is true when any middle comment has newlines
        boolean hasNewline = middleComments.stream()
            .anyMatch(c -> c.getType() == JsonItemType.LineComment || c.getValue().contains("\n"));
        item.setMiddleCommentHasNewline(hasNewline);

        middleComments.clear();
    }

    private boolean canAttachPostfix(JsonItem item, JsonToken token) {
        // Simple heuristic: can attach if on same line
        return item.getInputPosition().row() == token.inputPosition().row();
    }

    private String extractStringContent(String text) {
        // Remove surrounding quotes
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return unescapeString(text.substring(1, text.length() - 1));
        }
        return text;
    }

    private String unescapeString(String s) {
        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case '"' -> { result.append('"'); i += 2; }
                    case '\\' -> { result.append('\\'); i += 2; }
                    case '/' -> { result.append('/'); i += 2; }
                    case 'b' -> { result.append('\b'); i += 2; }
                    case 'f' -> { result.append('\f'); i += 2; }
                    case 'n' -> { result.append('\n'); i += 2; }
                    case 'r' -> { result.append('\r'); i += 2; }
                    case 't' -> { result.append('\t'); i += 2; }
                    case 'u' -> {
                        if (i + 5 < s.length()) {
                            String hex = s.substring(i + 2, i + 6);
                            try {
                                result.append((char) Integer.parseInt(hex, 16));
                                i += 6;
                            } catch (NumberFormatException e) {
                                result.append(c);
                                i++;
                            }
                        } else {
                            result.append(c);
                            i++;
                        }
                    }
                    default -> { result.append(c); i++; }
                }
            } else {
                result.append(c);
                i++;
            }
        }
        return result.toString();
    }

    private enum CommaStatus {
        EmptyCollection,
        ElementSeen,
        CommaSeen
    }

    private enum ObjectPhase {
        BeforePropName,
        AfterPropName,
        AfterColon,
        AfterPropValue,
        AfterComma
    }
}
