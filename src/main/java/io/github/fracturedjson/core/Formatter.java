package io.github.fracturedjson.core;

import io.github.fracturedjson.formatting.*;

import java.io.Writer;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Formats JSON with intelligent line breaks, alignment, and spacing.
 * <p>
 * The Formatter analyzes JSON structure and applies formatting based on complexity,
 * available space, and configuration options. It supports:
 * <ul>
 * <li>Inline formatting for simple structures</li>
 * <li>Compact multiline for arrays with many small items</li>
 * <li>Table formatting for consistent row structures</li>
 * <li>Expanded formatting for complex nested structures</li>
 * </ul>
 */
public class Formatter {
    private FracturedJsonOptions options;
    private ToIntFunction<String> stringLengthFunc;
    private PaddedFormattingTokens pads;
    private int currentDepth;

    /**
     * Creates a new Formatter with default options.
     */
    public Formatter() {
        this(FracturedJsonOptions.recommended());
    }

    /**
     * Creates a new Formatter with the specified options.
     *
     * @param options configuration options for formatting behavior
     */
    public Formatter(FracturedJsonOptions options) {
        this(options, Formatter::stringLengthByCharCount);
    }

    /**
     * Creates a new Formatter with the specified options and string length function.
     *
     * @param options configuration options for formatting behavior
     * @param stringLengthFunc function to calculate display length of strings (for Unicode support)
     */
    public Formatter(FracturedJsonOptions options, ToIntFunction<String> stringLengthFunc) {
        this.options = options;
        this.stringLengthFunc = stringLengthFunc;
    }

    /**
     * Default string length function that counts characters.
     */
    public static int stringLengthByCharCount(String s) {
        return s.length();
    }

    // Getters and Setters

    public FracturedJsonOptions getOptions() {
        return options;
    }

    public void setOptions(FracturedJsonOptions options) {
        this.options = options;
    }

    public ToIntFunction<String> getStringLengthFunc() {
        return stringLengthFunc;
    }

    public void setStringLengthFunc(ToIntFunction<String> stringLengthFunc) {
        this.stringLengthFunc = stringLengthFunc;
    }

    // Public API Methods

    /**
     * Formats a list of JsonItems and returns the result as a string.
     *
     * @param items the JsonItem tree to format
     * @return formatted JSON string
     */
    public String format(List<JsonItem> items) {
        return format(items, 0);
    }

    /**
     * Formats a list of JsonItems and returns the result as a string.
     *
     * @param items the JsonItem tree to format
     * @param startingDepth initial indentation depth
     * @return formatted JSON string
     */
    public String format(List<JsonItem> items, int startingDepth) {
        StringBuilderBuffer buffer = new StringBuilderBuffer();
        format(items, startingDepth, buffer);
        return buffer.asString();
    }

    /**
     * Formats a list of JsonItems and writes to the provided Writer.
     *
     * @param items the JsonItem tree to format
     * @param startingDepth initial indentation depth
     * @param writer the Writer to write formatted output to
     */
    public void format(List<JsonItem> items, int startingDepth, Writer writer) {
        WriterBuffer buffer = new WriterBuffer(writer);
        format(items, startingDepth, buffer);
    }

    /**
     * Formats a single JsonItem and returns the result as a string.
     *
     * @param item the JsonItem to format
     * @return formatted JSON string
     */
    public String format(JsonItem item) {
        return format(item, 0);
    }

    /**
     * Formats a single JsonItem and returns the result as a string.
     *
     * @param item the JsonItem to format
     * @param startingDepth initial indentation depth
     * @return formatted JSON string
     */
    public String format(JsonItem item, int startingDepth) {
        return format(List.of(item), startingDepth);
    }

    /**
     * Minifies JSON items, removing unnecessary whitespace while preserving comments if configured.
     *
     * @param items the JsonItem tree to minify
     * @return minified JSON string
     */
    public String minify(List<JsonItem> items) {
        StringBuilderBuffer buffer = new StringBuilderBuffer();
        minifyToBuffer(items, buffer);
        return buffer.asString();
    }

    /**
     * Minifies JSON items to a Writer.
     *
     * @param items the JsonItem tree to minify
     * @param writer the Writer to write minified output to
     */
    public void minify(List<JsonItem> items, Writer writer) {
        WriterBuffer buffer = new WriterBuffer(writer);
        minifyToBuffer(items, buffer);
    }

    // ==================== Core Formatting Logic ====================

    private void format(List<JsonItem> items, int startingDepth, FormattingBuffer buffer) {
        pads = new PaddedFormattingTokens(options, stringLengthFunc);
        currentDepth = startingDepth;

        // Compute lengths for all items
        for (JsonItem item : items) {
            computeItemLengths(item);
        }

        // Format each item
        boolean needsNewline = false;
        for (JsonItem item : items) {
            if (needsNewline) {
                buffer.endLine(pads.eol);
            }
            formatItem(item, buffer, true);
            needsNewline = true;
        }

        buffer.flush();
    }

    private void formatItem(JsonItem item, FormattingBuffer buffer, boolean isRoot) {
        switch (item.getType()) {
            case Array, Object -> formatContainer(item, buffer, isRoot, false);
            case BlankLine -> {
                if (options.isPreserveBlankLines()) {
                    buffer.add(pads.indent(currentDepth));
                }
            }
            case LineComment, BlockComment -> {
                if (options.getCommentPolicy() == CommentPolicy.Preserve) {
                    buffer.add(pads.indent(currentDepth));
                    buffer.add(item.getValue());
                }
            }
            default -> {
                // Primitive values
                buffer.add(pads.indent(currentDepth));
                inlineElement(item, buffer, true);
            }
        }
    }

    private void formatContainer(JsonItem item, FormattingBuffer buffer, boolean isRoot, boolean valueOnNewLine) {
        // When value is on a new line, use one more indent level for available length calculation
        int effectiveDepth = valueOnNewLine ? currentDepth + 1 : currentDepth;
        int availableLength = options.getMaxTotalLineLength() - pads.indentLen(effectiveDepth);
        // When value is on a new line, only the value needs to fit, not the property name/comments
        int lengthToCheck = valueOnNewLine ? item.getValueLength() : item.getMinimumTotalLength();

        // Check if we should always expand at this depth
        boolean forceExpand = options.getAlwaysExpandDepth() >= 0 &&
                             currentDepth <= options.getAlwaysExpandDepth();

        // Try inline formatting first
        if (!forceExpand &&
            options.getMaxInlineComplexity() >= 0 &&
            item.getComplexity() <= options.getMaxInlineComplexity() &&
            !item.isRequiresMultipleLines() &&
            lengthToCheck <= availableLength) {
            if (isRoot) {
                buffer.add(pads.indent(currentDepth));
            }
            formatContainerInline(item, buffer);
            return;
        }

        // For arrays, try compact multiline
        if (!forceExpand &&
            item.getType() == JsonItemType.Array &&
            options.getMaxCompactArrayComplexity() >= 0 &&
            item.getComplexity() <= options.getMaxCompactArrayComplexity() &&
            !item.isRequiresMultipleLines()) {
            if (tryFormatContainerCompactMultiline(item, buffer, isRoot)) {
                return;
            }
        }

        // Try table formatting for consistent structures
        if (options.getMaxTableRowComplexity() >= 0 &&
            item.getComplexity() <= options.getMaxTableRowComplexity()) {
            if (tryFormatContainerTable(item, buffer, isRoot)) {
                return;
            }
        }

        // Fall back to expanded formatting
        formatContainerExpanded(item, buffer, isRoot);
    }

    private void formatContainerInline(JsonItem item, FormattingBuffer buffer) {
        BracketPaddingType paddingType = determinePaddingType(item);

        buffer.add(pads.start(item.getType(), paddingType));

        List<JsonItem> children = getFormattableChildren(item);
        for (int i = 0; i < children.size(); i++) {
            if (i > 0) {
                buffer.add(pads.comma);
            }
            inlineElement(children.get(i), buffer, false);
        }

        buffer.add(pads.end(item.getType(), paddingType));
    }

    private boolean tryFormatContainerCompactMultiline(JsonItem item, FormattingBuffer buffer, boolean isRoot) {
        List<JsonItem> children = getFormattableChildren(item);
        if (children.size() < options.getMinCompactArrayRowItems()) {
            return false;
        }

        // Check if all children are simple enough for compact formatting
        for (JsonItem child : children) {
            JsonItemType childType = child.getType();
            if (childType == JsonItemType.BlockComment || childType == JsonItemType.LineComment) {
                return false;
            }
            if (child.getComplexity() > options.getMaxCompactArrayComplexity()) {
                return false;
            }
        }

        // Calculate available line space
        int availableLineSpace = options.getMaxTotalLineLength() - pads.indentLen(currentDepth + 1);

        // Check using average item width
        int totalLength = children.stream().mapToInt(JsonItem::getMinimumTotalLength).sum();
        int avgItemWidth = pads.commaLen + totalLength / children.size();

        if (avgItemWidth * options.getMinCompactArrayRowItems() > availableLineSpace) {
            return false;
        }

        // Calculate items per row using max item length
        int maxItemLen = children.stream()
            .mapToInt(JsonItem::getMinimumTotalLength)
            .max()
            .orElse(0);
        int itemsPerRow = Math.max(1, availableLineSpace / (maxItemLen + pads.commaLen));
        if (itemsPerRow < options.getMinCompactArrayRowItems()) {
            return false;
        }

        // Format compact multiline
        if (isRoot) {
            buffer.add(pads.indent(currentDepth));
        }
        buffer.add(pads.arrStart());
        buffer.endLine(pads.eol);

        currentDepth++;

        int itemsOnRow = 0;
        for (int i = 0; i < children.size(); i++) {
            JsonItem child = children.get(i);

            if (itemsOnRow == 0) {
                buffer.add(pads.indent(currentDepth));
            }

            inlineElement(child, buffer, false);

            if (i < children.size() - 1) {
                buffer.add(pads.comma);
            }

            itemsOnRow++;
            if (itemsOnRow >= itemsPerRow && i < children.size() - 1) {
                buffer.endLine(pads.eol);
                itemsOnRow = 0;
            }
        }

        buffer.endLine(pads.eol);
        currentDepth--;

        buffer.add(pads.indent(currentDepth));
        buffer.add(pads.arrEnd());

        return true;
    }

    private boolean tryFormatContainerTable(JsonItem item, FormattingBuffer buffer, boolean isRoot) {
        List<JsonItem> children = getFormattableChildren(item);
        if (children.isEmpty()) {
            return false;
        }

        // Table formatting doesn't work with standalone comments
        for (JsonItem child : children) {
            JsonItemType childType = child.getType();
            if (childType == JsonItemType.BlockComment || childType == JsonItemType.LineComment) {
                return false;
            }
        }

        // Table formatting doesn't work with multiline middle comments
        for (JsonItem child : children) {
            if (child.isMiddleCommentHasNewline()) {
                return false;
            }
        }

        // Table row elements must be inlineable
        if (options.getMaxInlineComplexity() < 0) {
            return false;
        }
        for (JsonItem child : children) {
            if (child.getComplexity() > options.getMaxInlineComplexity()) {
                return false;
            }
        }

        // Create and measure table template
        TableTemplate template = new TableTemplate(pads, options.getNumberListAlignment());
        template.measureTableRoot(item, true);

        // Check if table fits
        int availableWidth = options.getMaxTotalLineLength() - pads.indentLen(currentDepth + 1);
        if (!template.tryToFit(availableWidth)) {
            return false;
        }

        // Format as table
        if (isRoot) {
            buffer.add(pads.indent(currentDepth));
        }
        buffer.add(pads.start(item.getType()));
        buffer.endLine(pads.eol);

        currentDepth++;

        for (int i = 0; i < children.size(); i++) {
            buffer.add(pads.indent(currentDepth));
            formatTableRow(children.get(i), buffer, template, i == children.size() - 1);
            buffer.endLine(pads.eol);
        }

        currentDepth--;

        buffer.add(pads.indent(currentDepth));
        buffer.add(pads.end(item.getType()));

        return true;
    }

    private void formatTableRow(JsonItem item, FormattingBuffer buffer, TableTemplate template, boolean isLast) {
        // Format property name if present
        if (!item.getName().isEmpty()) {
            buffer.add("\"" + item.getName() + "\"");
            if (options.isColonBeforePropNamePadding()) {
                buffer.add(pads.colon);
                buffer.spaces(template.nameLength - item.getNameLength());
            } else {
                buffer.spaces(template.nameLength - item.getNameLength());
                buffer.add(pads.colon);
            }
        }

        // Format value based on type
        switch (item.getType()) {
            case Number -> {
                if (template.type == TableColumnType.Number) {
                    String commaStr = !isLast ? pads.comma : pads.dummyComma;
                    template.formatNumber(buffer, item, commaStr);
                } else {
                    buffer.add(item.getValue());
                    if (!isLast) {
                        buffer.add(pads.comma);
                    }
                }
            }
            case Array, Object -> {
                if (!template.children.isEmpty()) {
                    formatTableRowComposite(item, buffer, template);
                } else {
                    formatContainerInline(item, buffer);
                }
                if (!isLast) {
                    buffer.add(pads.comma);
                }
            }
            default -> {
                buffer.add(item.getValue());
                buffer.spaces(template.maxValueLength - item.getValueLength());
                if (!isLast) {
                    buffer.add(pads.comma);
                }
            }
        }
    }

    private void formatTableRowComposite(JsonItem item, FormattingBuffer buffer, TableTemplate template) {
        BracketPaddingType paddingType = determinePaddingType(item);
        buffer.add(pads.start(item.getType(), paddingType));

        List<JsonItem> children = getFormattableChildren(item);
        for (int i = 0; i < children.size(); i++) {
            JsonItem child = children.get(i);

            if (i > 0) {
                buffer.add(pads.comma);
            }

            // Output property name if this is an object
            if (!child.getName().isEmpty()) {
                buffer.add("\"" + child.getName() + "\"");
                buffer.add(pads.colon);
            }

            // Find the child template for this position
            String childLocation = item.getType() == JsonItemType.Object ?
                                  child.getName() : String.valueOf(i);
            TableTemplate childTemplate = template.children.stream()
                .filter(t -> t.locationInParent.equals(childLocation))
                .findFirst()
                .orElse(null);

            if (childTemplate != null) {
                // Format using the child template for alignment
                switch (child.getType()) {
                    case Number -> {
                        if (childTemplate.type == TableColumnType.Number) {
                            childTemplate.formatNumber(buffer, child, "");
                        } else {
                            buffer.add(child.getValue());
                            buffer.spaces(childTemplate.maxValueLength - child.getValueLength());
                        }
                    }
                    case Array, Object -> {
                        if (!childTemplate.children.isEmpty()) {
                            formatTableRowComposite(child, buffer, childTemplate);
                        } else {
                            formatContainerInline(child, buffer);
                        }
                    }
                    default -> {
                        buffer.add(child.getValue());
                        buffer.spaces(childTemplate.maxValueLength - child.getValueLength());
                    }
                }
            } else {
                // No template - format inline without padding
                inlineElement(child, buffer, false);
            }
        }

        buffer.add(pads.end(item.getType(), paddingType));
    }

    private void formatContainerExpanded(JsonItem item, FormattingBuffer buffer, boolean isRoot) {
        List<JsonItem> children = getFormattableChildren(item);

        if (isRoot) {
            buffer.add(pads.indent(currentDepth));
        }
        buffer.add(pads.start(item.getType()));

        if (children.isEmpty()) {
            buffer.add(pads.end(item.getType(), BracketPaddingType.Empty));
            return;
        }

        buffer.endLine(pads.eol);
        currentDepth++;

        // Calculate name padding for objects
        int namePadding = calculatePropertyNamePadding(children, item.getType());

        for (int i = 0; i < children.size(); i++) {
            boolean isLastValue = isLastValueChild(children, i);
            formatExpandedChild(children.get(i), buffer, namePadding, isLastValue);
        }

        currentDepth--;
        buffer.add(pads.indent(currentDepth));
        buffer.add(pads.end(item.getType()));
    }

    private int calculatePropertyNamePadding(List<JsonItem> children, JsonItemType itemType) {
        if (itemType != JsonItemType.Object) {
            return 0;
        }

        // Only consider children with names
        List<JsonItem> valueChildren = children.stream()
            .filter(child -> !child.getName().isEmpty() &&
                           child.getType() != JsonItemType.BlankLine &&
                           child.getType() != JsonItemType.LineComment &&
                           child.getType() != JsonItemType.BlockComment)
            .toList();

        if (valueChildren.isEmpty()) {
            return 0;
        }

        // Check if any child has a multiline comment between name and value
        boolean hasMultilineMiddleComment = valueChildren.stream()
            .anyMatch(JsonItem::isMiddleCommentHasNewline);
        if (hasMultilineMiddleComment) {
            return 0;
        }

        int maxNameLen = valueChildren.stream()
            .mapToInt(JsonItem::getNameLength)
            .max()
            .orElse(0);
        int minNameLen = valueChildren.stream()
            .mapToInt(JsonItem::getNameLength)
            .min()
            .orElse(0);
        int paddingNeeded = maxNameLen - minNameLen;

        if (paddingNeeded > options.getMaxPropNamePadding()) {
            return 0;
        }

        // Calculate atomic item size
        int maxMiddleCommentLen = valueChildren.stream()
            .mapToInt(JsonItem::getMiddleCommentLength)
            .max()
            .orElse(0);

        int maxAtomicValueLen = valueChildren.stream()
            .filter(child -> child.getType() != JsonItemType.Array &&
                           child.getType() != JsonItemType.Object)
            .mapToInt(JsonItem::getValueLength)
            .max()
            .orElse(0);

        int maxPostfixLen = valueChildren.stream()
            .mapToInt(JsonItem::getPostfixCommentLength)
            .max()
            .orElse(0);

        int atomicItemSize = maxNameLen + pads.colonLen + maxMiddleCommentLen +
                            maxAtomicValueLen + maxPostfixLen + pads.commaLen;

        int indentLen = pads.indentLen(currentDepth);
        int availableSpace = options.getMaxTotalLineLength() - indentLen;

        if (atomicItemSize > availableSpace) {
            return 0;
        }

        return maxNameLen;
    }

    private boolean isLastValueChild(List<JsonItem> children, int index) {
        if (index >= children.size() - 1) {
            return true;
        }

        for (int i = index + 1; i < children.size(); i++) {
            JsonItemType type = children.get(i).getType();
            if (type != JsonItemType.BlankLine &&
                type != JsonItemType.LineComment &&
                type != JsonItemType.BlockComment) {
                return false;
            }
        }
        return true;
    }

    private void formatExpandedChild(JsonItem child, FormattingBuffer buffer, int namePadding, boolean isLast) {
        switch (child.getType()) {
            case BlankLine -> {
                if (options.isPreserveBlankLines()) {
                    buffer.endLine(pads.eol);
                }
            }
            case LineComment, BlockComment -> {
                if (options.getCommentPolicy() == CommentPolicy.Preserve) {
                    buffer.add(pads.indent(currentDepth));
                    buffer.add(child.getValue());
                    buffer.endLine(pads.eol);
                }
            }
            case Array, Object -> {
                // Output prefix comment on its own line if present
                if (!child.getPrefixComment().isEmpty() &&
                    options.getCommentPolicy() == CommentPolicy.Preserve) {
                    buffer.add(pads.indent(currentDepth));
                    buffer.add(child.getPrefixComment());
                    buffer.endLine(pads.eol);
                }

                buffer.add(pads.indent(currentDepth));
                formatPropertyName(child, buffer, namePadding);

                // Output middle comment
                boolean valueOnNewLine = false;
                if (!child.getMiddleComment().isEmpty() &&
                    options.getCommentPolicy() == CommentPolicy.Preserve) {
                    buffer.add(child.getMiddleComment());
                    if (child.isMiddleCommentHasNewline() ||
                        (namePadding == 0 && !child.getName().isEmpty())) {
                        buffer.endLine(pads.eol);
                        buffer.add(pads.indent(currentDepth + 1));
                        valueOnNewLine = true;
                    } else {
                        buffer.add(pads.comment);
                    }
                }

                // Check if value would exceed line length
                if (!valueOnNewLine && !child.getName().isEmpty()) {
                    int prefixLen = pads.indentLen(currentDepth) +
                                   1 + child.getNameLength() + 1 +
                                   (namePadding > 0 ? namePadding - child.getNameLength() : 0) +
                                   pads.colonLen +
                                   child.getMiddleCommentLength() +
                                   (!child.getMiddleComment().isEmpty() ? pads.commentLen : 0);
                    boolean wouldFit = prefixLen + child.getMinimumTotalLength() <=
                                      options.getMaxTotalLineLength();
                    if (!wouldFit && !child.isRequiresMultipleLines()) {
                        buffer.endLine(pads.eol);
                        buffer.add(pads.indent(currentDepth + 1));
                        valueOnNewLine = true;
                    }
                }

                formatContainer(child, buffer, false, valueOnNewLine);
                if (!isLast) {
                    buffer.add(pads.comma);
                }
                buffer.endLine(pads.eol);
            }
            default -> {
                // Output prefix comment on its own line if present
                if (!child.getPrefixComment().isEmpty() &&
                    options.getCommentPolicy() == CommentPolicy.Preserve) {
                    buffer.add(pads.indent(currentDepth));
                    buffer.add(child.getPrefixComment());
                    buffer.endLine(pads.eol);
                }

                buffer.add(pads.indent(currentDepth));
                formatPropertyName(child, buffer, namePadding);

                // Output middle comment
                if (!child.getMiddleComment().isEmpty() &&
                    options.getCommentPolicy() == CommentPolicy.Preserve) {
                    buffer.add(child.getMiddleComment());
                    if (child.isMiddleCommentHasNewline() ||
                        (namePadding == 0 && !child.getName().isEmpty())) {
                        buffer.endLine(pads.eol);
                        buffer.add(pads.indent(currentDepth + 1));
                    } else {
                        buffer.add(pads.comment);
                    }
                }

                buffer.add(child.getValue());
                if (!isLast) {
                    buffer.add(pads.comma);
                }
                buffer.endLine(pads.eol);
            }
        }
    }

    private void formatPropertyName(JsonItem item, FormattingBuffer buffer, int namePadding) {
        if (item.getName().isEmpty()) {
            return;
        }

        buffer.add("\"" + item.getName() + "\"");

        if (options.isColonBeforePropNamePadding()) {
            buffer.add(pads.colon);
            buffer.spaces(Math.max(0, namePadding - item.getNameLength()));
        } else {
            buffer.spaces(Math.max(0, namePadding - item.getNameLength()));
            buffer.add(pads.colon);
        }
    }

    // ==================== Inline Element Formatting ====================

    private void inlineElement(JsonItem item, FormattingBuffer buffer, boolean includeComments) {
        // Prefix comment
        if (includeComments && !item.getPrefixComment().isEmpty() &&
            options.getCommentPolicy() == CommentPolicy.Preserve) {
            buffer.add(item.getPrefixComment());
            buffer.add(pads.comment);
        }

        // Property name
        if (!item.getName().isEmpty()) {
            buffer.add("\"" + item.getName() + "\"");
            buffer.add(pads.colon);
        }

        // Middle comment
        if (includeComments && !item.getMiddleComment().isEmpty() &&
            options.getCommentPolicy() == CommentPolicy.Preserve) {
            buffer.add(item.getMiddleComment());
            buffer.add(pads.comment);
        }

        // Value
        if (item.getType() == JsonItemType.Array || item.getType() == JsonItemType.Object) {
            formatContainerInline(item, buffer);
        } else {
            buffer.add(item.getValue());
        }

        // Postfix comment
        if (includeComments && !item.getPostfixComment().isEmpty() &&
            options.getCommentPolicy() == CommentPolicy.Preserve) {
            buffer.add(pads.comment);
            buffer.add(item.getPostfixComment());
        }
    }

    // ==================== Measurement ====================

    private void computeItemLengths(JsonItem item) {
        item.setNameLength(!item.getName().isEmpty() ?
            stringLengthFunc.applyAsInt("\"" + item.getName() + "\"") : 0);

        item.setPrefixCommentLength(!item.getPrefixComment().isEmpty() ?
            stringLengthFunc.applyAsInt(item.getPrefixComment()) + pads.commentLen : 0);

        item.setMiddleCommentLength(!item.getMiddleComment().isEmpty() ?
            stringLengthFunc.applyAsInt(item.getMiddleComment()) + pads.commentLen : 0);

        item.setPostfixCommentLength(!item.getPostfixComment().isEmpty() ?
            stringLengthFunc.applyAsInt(item.getPostfixComment()) + pads.commentLen : 0);

        switch (item.getType()) {
            case Null -> {
                item.setValueLength(pads.literalNullLen);
                item.setComplexity(0);
            }
            case True -> {
                item.setValueLength(pads.literalTrueLen);
                item.setComplexity(0);
            }
            case False -> {
                item.setValueLength(pads.literalFalseLen);
                item.setComplexity(0);
            }
            case String, Number -> {
                item.setValueLength(stringLengthFunc.applyAsInt(item.getValue()));
                item.setComplexity(0);
            }
            case Array, Object -> computeContainerLengths(item);
            default -> {
                item.setValueLength(stringLengthFunc.applyAsInt(item.getValue()));
                item.setComplexity(0);
            }
        }

        item.setMinimumTotalLength(calculateMinimumLength(item));
    }

    private void computeContainerLengths(JsonItem item) {
        List<JsonItem> children = getFormattableChildren(item);

        if (children.isEmpty()) {
            item.setValueLength(pads.startLen(item.getType(), BracketPaddingType.Empty) +
                               pads.endLen(item.getType(), BracketPaddingType.Empty));
            item.setComplexity(0);
            item.setRequiresMultipleLines(false);
            return;
        }

        // Recursively compute lengths for children
        for (JsonItem child : children) {
            computeItemLengths(child);
        }

        // Calculate complexity
        int maxChildComplexity = children.stream()
            .mapToInt(JsonItem::getComplexity)
            .max()
            .orElse(0);
        item.setComplexity(maxChildComplexity + 1);

        // Calculate inline length
        BracketPaddingType paddingType = determinePaddingType(item);
        int bracketsLen = pads.startLen(item.getType(), paddingType) +
                         pads.endLen(item.getType(), paddingType);
        int childrenLen = children.stream()
            .mapToInt(JsonItem::getMinimumTotalLength)
            .sum();
        int commasLen = children.size() > 1 ? (children.size() - 1) * pads.commaLen : 0;

        item.setValueLength(bracketsLen + childrenLen + commasLen);

        // Check if multiple lines are required
        boolean requiresMultipleLines = children.stream().anyMatch(JsonItem::isRequiresMultipleLines) ||
            item.getComplexity() > options.getMaxInlineComplexity() ||
            children.stream().anyMatch(JsonItem::isMiddleCommentHasNewline) ||
            children.stream().anyMatch(JsonItem::isPostCommentLineStyle) ||
            children.stream().anyMatch(child -> {
                JsonItemType type = child.getType();
                return type == JsonItemType.BlockComment || type == JsonItemType.LineComment;
            });

        item.setRequiresMultipleLines(requiresMultipleLines);

        // Line-style middle comments force full expansion
        for (JsonItem child : children) {
            if (child.isMiddleCommentLineStyle() &&
                (child.getType() == JsonItemType.Array || child.getType() == JsonItemType.Object)) {
                child.setRequiresMultipleLines(true);
            }
        }
    }

    private int calculateMinimumLength(JsonItem item) {
        int length = item.getValueLength();

        if (!item.getName().isEmpty()) {
            length += item.getNameLength() + pads.colonLen;
        }

        length += item.getPrefixCommentLength() +
                 item.getMiddleCommentLength() +
                 item.getPostfixCommentLength();

        return length;
    }

    // ==================== Utility Methods ====================

    private BracketPaddingType determinePaddingType(JsonItem item) {
        List<JsonItem> children = getFormattableChildren(item);
        if (children.isEmpty()) {
            return BracketPaddingType.Empty;
        }
        boolean allSimple = children.stream().allMatch(child -> child.getComplexity() == 0);
        return allSimple ? BracketPaddingType.Simple : BracketPaddingType.Complex;
    }

    private List<JsonItem> getFormattableChildren(JsonItem item) {
        return item.getChildren().stream()
            .filter(child -> switch (child.getType()) {
                case BlankLine -> options.isPreserveBlankLines();
                case LineComment, BlockComment -> options.getCommentPolicy() == CommentPolicy.Preserve;
                default -> true;
            })
            .toList();
    }

    // ==================== Minification ====================

    private void minifyToBuffer(List<JsonItem> items, FormattingBuffer buffer) {
        for (JsonItem item : items) {
            minifyItem(item, buffer);
        }
        buffer.flush();
    }

    private void minifyItem(JsonItem item, FormattingBuffer buffer) {
        switch (item.getType()) {
            case Array -> {
                buffer.add("[");
                List<JsonItem> children = item.getChildren().stream()
                    .filter(child -> {
                        JsonItemType type = child.getType();
                        return type != JsonItemType.BlankLine &&
                               type != JsonItemType.LineComment &&
                               type != JsonItemType.BlockComment;
                    })
                    .toList();
                for (int i = 0; i < children.size(); i++) {
                    JsonItem child = children.get(i);
                    if (!child.getName().isEmpty()) {
                        buffer.add("\"" + child.getName() + "\":");
                    }
                    minifyItem(child, buffer);
                    if (i < children.size() - 1) {
                        buffer.add(",");
                    }
                }
                buffer.add("]");
            }
            case Object -> {
                buffer.add("{");
                List<JsonItem> children = item.getChildren().stream()
                    .filter(child -> {
                        JsonItemType type = child.getType();
                        return type != JsonItemType.BlankLine &&
                               type != JsonItemType.LineComment &&
                               type != JsonItemType.BlockComment;
                    })
                    .toList();
                for (int i = 0; i < children.size(); i++) {
                    JsonItem child = children.get(i);
                    if (!child.getName().isEmpty()) {
                        buffer.add("\"" + child.getName() + "\":");
                    }
                    minifyItem(child, buffer);
                    if (i < children.size() - 1) {
                        buffer.add(",");
                    }
                }
                buffer.add("}");
            }
            case BlankLine, LineComment, BlockComment -> {
                // Skip in minified output
            }
            default -> buffer.add(item.getValue());
        }
    }
}
