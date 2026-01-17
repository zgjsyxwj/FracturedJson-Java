package io.github.fracturedjson.formatting;

import io.github.fracturedjson.core.EolStyle;
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.core.JsonItemType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Manages formatting tokens with appropriate padding based on options.
 * <p>
 * This class pre-computes commonly used formatting strings (brackets, commas, colons, etc.)
 * with appropriate padding and caches them for efficient access during formatting.
 */
public class PaddedFormattingTokens {
    // Token strings
    public final String comma;
    public final String colon;
    public final String comment;
    public final String eol;
    public final String dummyComma;

    // Token lengths
    public final int commaLen;
    public final int colonLen;
    public final int commentLen;
    public final int literalNullLen;
    public final int literalTrueLen;
    public final int literalFalseLen;
    public final int prefixStringLen;

    // Bracket arrays indexed by BracketPaddingType ordinal
    private final String[] arrStarts;
    private final String[] arrEnds;
    private final String[] objStarts;
    private final String[] objEnds;

    private final int[] arrStartLens;
    private final int[] arrEndLens;
    private final int[] objStartLens;
    private final int[] objEndLens;

    // Cached indent strings
    private final List<String> indentCache = new ArrayList<>();
    private final String baseIndent;
    private final String prefixString;
    private final ToIntFunction<String> strLenFunc;

    /**
     * Creates a new PaddedFormattingTokens instance.
     *
     * @param options The formatting options to use
     * @param strLenFunc Function to calculate display length of strings (for Unicode support)
     */
    public PaddedFormattingTokens(FracturedJsonOptions options, ToIntFunction<String> strLenFunc) {
        this.strLenFunc = strLenFunc;

        // Set up EOL string based on options
        eol = switch (options.getJsonEolStyle()) {
            case Crlf -> "\r\n";
            case Lf -> "\n";
            case Default -> System.lineSeparator();
        };

        // Set up indent string
        baseIndent = options.isUseTabToIndent() ? "\t" : " ".repeat(options.getIndentSpaces());

        prefixString = options.getPrefixString();
        prefixStringLen = strLenFunc.applyAsInt(prefixString);

        // Set up tokens with padding
        comma = options.isCommaPadding() ? ", " : ",";
        colon = options.isColonPadding() ? ": " : ":";
        comment = options.isCommentPadding() ? " " : "";
        dummyComma = " ".repeat(comma.length());

        commaLen = strLenFunc.applyAsInt(comma);
        colonLen = strLenFunc.applyAsInt(colon);
        commentLen = strLenFunc.applyAsInt(comment);

        // Calculate literal lengths
        literalNullLen = strLenFunc.applyAsInt("null");
        literalTrueLen = strLenFunc.applyAsInt("true");
        literalFalseLen = strLenFunc.applyAsInt("false");

        // Set up bracket padding variations
        String simplePad = options.isSimpleBracketPadding() ? " " : "";
        String nestedPad = options.isNestedBracketPadding() ? " " : "";

        // Array brackets: [empty], [simple ], [ nested ]
        arrStarts = new String[]{
            "[",                    // Empty
            "[" + simplePad,        // Simple
            "[" + nestedPad         // Complex/Nested
        };
        arrEnds = new String[]{
            "]",                    // Empty
            simplePad + "]",        // Simple
            nestedPad + "]"         // Complex/Nested
        };

        // Object brackets: {empty}, {simple }, { nested }
        objStarts = new String[]{
            "{",                    // Empty
            "{" + simplePad,        // Simple
            "{" + nestedPad         // Complex/Nested
        };
        objEnds = new String[]{
            "}",                    // Empty
            simplePad + "}",        // Simple
            nestedPad + "}"         // Complex/Nested
        };

        // Calculate bracket lengths
        arrStartLens = new int[arrStarts.length];
        arrEndLens = new int[arrEnds.length];
        objStartLens = new int[objStarts.length];
        objEndLens = new int[objEnds.length];

        for (int i = 0; i < arrStarts.length; i++) {
            arrStartLens[i] = strLenFunc.applyAsInt(arrStarts[i]);
            arrEndLens[i] = strLenFunc.applyAsInt(arrEnds[i]);
            objStartLens[i] = strLenFunc.applyAsInt(objStarts[i]);
            objEndLens[i] = strLenFunc.applyAsInt(objEnds[i]);
        }

        // Initialize indent cache with base level
        indentCache.add(prefixString);
    }

    // Array bracket accessors

    public String arrStart(BracketPaddingType paddingType) {
        return arrStarts[paddingType.ordinal()];
    }

    public String arrStart() {
        return arrStart(BracketPaddingType.Complex);
    }

    public String arrEnd(BracketPaddingType paddingType) {
        return arrEnds[paddingType.ordinal()];
    }

    public String arrEnd() {
        return arrEnd(BracketPaddingType.Complex);
    }

    public int arrStartLen(BracketPaddingType paddingType) {
        return arrStartLens[paddingType.ordinal()];
    }

    public int arrStartLen() {
        return arrStartLen(BracketPaddingType.Complex);
    }

    public int arrEndLen(BracketPaddingType paddingType) {
        return arrEndLens[paddingType.ordinal()];
    }

    public int arrEndLen() {
        return arrEndLen(BracketPaddingType.Complex);
    }

    // Object bracket accessors

    public String objStart(BracketPaddingType paddingType) {
        return objStarts[paddingType.ordinal()];
    }

    public String objStart() {
        return objStart(BracketPaddingType.Complex);
    }

    public String objEnd(BracketPaddingType paddingType) {
        return objEnds[paddingType.ordinal()];
    }

    public String objEnd() {
        return objEnd(BracketPaddingType.Complex);
    }

    public int objStartLen(BracketPaddingType paddingType) {
        return objStartLens[paddingType.ordinal()];
    }

    public int objStartLen() {
        return objStartLen(BracketPaddingType.Complex);
    }

    public int objEndLen(BracketPaddingType paddingType) {
        return objEndLens[paddingType.ordinal()];
    }

    public int objEndLen() {
        return objEndLen(BracketPaddingType.Complex);
    }

    // Generic bracket accessors based on type

    public String start(JsonItemType type, BracketPaddingType paddingType) {
        return switch (type) {
            case Array -> arrStart(paddingType);
            case Object -> objStart(paddingType);
            default -> throw new IllegalArgumentException("Type must be Array or Object");
        };
    }

    public String start(JsonItemType type) {
        return start(type, BracketPaddingType.Complex);
    }

    public String end(JsonItemType type, BracketPaddingType paddingType) {
        return switch (type) {
            case Array -> arrEnd(paddingType);
            case Object -> objEnd(paddingType);
            default -> throw new IllegalArgumentException("Type must be Array or Object");
        };
    }

    public String end(JsonItemType type) {
        return end(type, BracketPaddingType.Complex);
    }

    public int startLen(JsonItemType type, BracketPaddingType paddingType) {
        return switch (type) {
            case Array -> arrStartLen(paddingType);
            case Object -> objStartLen(paddingType);
            default -> throw new IllegalArgumentException("Type must be Array or Object");
        };
    }

    public int startLen(JsonItemType type) {
        return startLen(type, BracketPaddingType.Complex);
    }

    public int endLen(JsonItemType type, BracketPaddingType paddingType) {
        return switch (type) {
            case Array -> arrEndLen(paddingType);
            case Object -> objEndLen(paddingType);
            default -> throw new IllegalArgumentException("Type must be Array or Object");
        };
    }

    public int endLen(JsonItemType type) {
        return endLen(type, BracketPaddingType.Complex);
    }

    /**
     * Returns an indent string for the given nesting level.
     * Caches indent strings for efficient repeated access.
     *
     * @param level the nesting level (must be non-negative)
     * @return the indent string for the given level
     */
    public String indent(int level) {
        if (level < 0) {
            throw new IllegalArgumentException("Indent level must be non-negative");
        }

        // Extend cache if needed
        while (indentCache.size() <= level) {
            String prevIndent = indentCache.get(indentCache.size() - 1);
            indentCache.add(prevIndent + baseIndent);
        }

        return indentCache.get(level);
    }

    /**
     * Returns the display length of an indent at the given level.
     *
     * @param level the nesting level
     * @return the display length of the indent
     */
    public int indentLen(int level) {
        return strLenFunc.applyAsInt(indent(level));
    }
}
