package io.github.fracturedjson.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A distinct thing that can be wherever JSON values are expected in a JSON-with-comments doc.
 * <p>
 * This could be an actual data value, such as a string, number, array, etc. (generally referred to
 * here as "elements"), or it could be a blank line or standalone comment. In some cases, comments
 * won't be standalone JsonItems, but will instead be attached to elements to which they seem to belong.
 * <p>
 * Much of this data is produced by the Parser, but some of the properties - like all the length ones -
 * are not set by Parser, but rather, provided for use by Formatter.
 */
public class JsonItem {
    /**
     * The type of this JSON item.
     */
    private JsonItemType type;

    /**
     * Position in the input where this item was found.
     */
    private InputPosition inputPosition = InputPosition.START;

    /**
     * A measure of how deeply nested this item is.
     */
    private int complexity = 0;

    /**
     * The property name if this item is a value in an object.
     */
    private String name = "";

    /**
     * The text representation of this item's value (for primitives).
     */
    private String value = "";

    /**
     * Comment that appears before this item on the same line.
     */
    private String prefixComment = "";

    /**
     * Comment that appears between the property name and value (for object properties).
     */
    private String middleComment = "";

    /**
     * Whether the middle comment contains a newline.
     */
    private boolean middleCommentHasNewline = false;

    /**
     * Whether the middle comment is a line-style comment (// style).
     * Line comments force all child containers to be fully expanded.
     */
    private boolean isMiddleCommentLineStyle = false;

    /**
     * Comment that appears after this item on the same line.
     */
    private String postfixComment = "";

    /**
     * Whether the postfix comment is a line-style comment (// style).
     */
    private boolean isPostCommentLineStyle = false;

    /**
     * Calculated length of the name for formatting purposes.
     */
    private int nameLength = 0;

    /**
     * Calculated length of the value for formatting purposes.
     */
    private int valueLength = 0;

    /**
     * Calculated length of the prefix comment for formatting purposes.
     */
    private int prefixCommentLength = 0;

    /**
     * Calculated length of the middle comment for formatting purposes.
     */
    private int middleCommentLength = 0;

    /**
     * Calculated length of the postfix comment for formatting purposes.
     */
    private int postfixCommentLength = 0;

    /**
     * Minimum total length this item requires when formatted.
     */
    private int minimumTotalLength = 0;

    /**
     * Whether this item requires multiple lines when formatted.
     */
    private boolean requiresMultipleLines = false;

    /**
     * Child items (for arrays and objects).
     */
    private List<JsonItem> children = List.of();

    /**
     * Creates a new JsonItem with the specified type.
     *
     * @param type the type of this JSON item
     */
    public JsonItem(JsonItemType type) {
        this.type = type;
    }

    /**
     * Creates a new JsonItem with type Null.
     */
    public JsonItem() {
        this(JsonItemType.Null);
    }

    // Getters and Setters

    public JsonItemType getType() {
        return type;
    }

    public void setType(JsonItemType type) {
        this.type = type;
    }

    public InputPosition getInputPosition() {
        return inputPosition;
    }

    public void setInputPosition(InputPosition inputPosition) {
        this.inputPosition = inputPosition;
    }

    public int getComplexity() {
        return complexity;
    }

    public void setComplexity(int complexity) {
        this.complexity = complexity;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getPrefixComment() {
        return prefixComment;
    }

    public void setPrefixComment(String prefixComment) {
        this.prefixComment = prefixComment;
    }

    public String getMiddleComment() {
        return middleComment;
    }

    public void setMiddleComment(String middleComment) {
        this.middleComment = middleComment;
    }

    public boolean isMiddleCommentHasNewline() {
        return middleCommentHasNewline;
    }

    public void setMiddleCommentHasNewline(boolean middleCommentHasNewline) {
        this.middleCommentHasNewline = middleCommentHasNewline;
    }

    public boolean isMiddleCommentLineStyle() {
        return isMiddleCommentLineStyle;
    }

    public void setMiddleCommentLineStyle(boolean middleCommentLineStyle) {
        isMiddleCommentLineStyle = middleCommentLineStyle;
    }

    public String getPostfixComment() {
        return postfixComment;
    }

    public void setPostfixComment(String postfixComment) {
        this.postfixComment = postfixComment;
    }

    public boolean isPostCommentLineStyle() {
        return isPostCommentLineStyle;
    }

    public void setPostCommentLineStyle(boolean postCommentLineStyle) {
        isPostCommentLineStyle = postCommentLineStyle;
    }

    public int getNameLength() {
        return nameLength;
    }

    public void setNameLength(int nameLength) {
        this.nameLength = nameLength;
    }

    public int getValueLength() {
        return valueLength;
    }

    public void setValueLength(int valueLength) {
        this.valueLength = valueLength;
    }

    public int getPrefixCommentLength() {
        return prefixCommentLength;
    }

    public void setPrefixCommentLength(int prefixCommentLength) {
        this.prefixCommentLength = prefixCommentLength;
    }

    public int getMiddleCommentLength() {
        return middleCommentLength;
    }

    public void setMiddleCommentLength(int middleCommentLength) {
        this.middleCommentLength = middleCommentLength;
    }

    public int getPostfixCommentLength() {
        return postfixCommentLength;
    }

    public void setPostfixCommentLength(int postfixCommentLength) {
        this.postfixCommentLength = postfixCommentLength;
    }

    public int getMinimumTotalLength() {
        return minimumTotalLength;
    }

    public void setMinimumTotalLength(int minimumTotalLength) {
        this.minimumTotalLength = minimumTotalLength;
    }

    public boolean isRequiresMultipleLines() {
        return requiresMultipleLines;
    }

    public void setRequiresMultipleLines(boolean requiresMultipleLines) {
        this.requiresMultipleLines = requiresMultipleLines;
    }

    public List<JsonItem> getChildren() {
        return children;
    }

    public void setChildren(List<JsonItem> children) {
        this.children = children;
    }

    @Override
    public String toString() {
        String shortName = name.length() <= 15 ? name : name.substring(0, 12) + "...";
        String shortVal = value.length() <= 15 ? value : value.substring(0, 12) + "...";
        return "{ Name = " + shortName + ", Value = " + shortVal + " }";
    }

    // Static factory methods

    /**
     * Creates a JsonItem for a null value.
     *
     * @return a new JsonItem representing null
     */
    public static JsonItem nullItem() {
        JsonItem item = new JsonItem(JsonItemType.Null);
        item.setValue("null");
        return item;
    }

    /**
     * Creates a JsonItem for a boolean value.
     *
     * @param value the boolean value
     * @return a new JsonItem representing the boolean
     */
    public static JsonItem booleanItem(boolean value) {
        JsonItem item = new JsonItem(value ? JsonItemType.True : JsonItemType.False);
        item.setValue(String.valueOf(value));
        return item;
    }

    /**
     * Creates a JsonItem for a string value.
     *
     * @param value the string value
     * @return a new JsonItem representing the string
     */
    public static JsonItem stringItem(String value) {
        JsonItem item = new JsonItem(JsonItemType.String);
        item.setValue("\"" + escapeString(value) + "\"");
        return item;
    }

    /**
     * Creates a JsonItem for a number value.
     *
     * @param value the number value
     * @return a new JsonItem representing the number
     */
    public static JsonItem numberItem(Number value) {
        JsonItem item = new JsonItem(JsonItemType.Number);
        item.setValue(value.toString());
        return item;
    }

    /**
     * Creates a JsonItem for an array.
     *
     * @param children the child items
     * @return a new JsonItem representing the array
     */
    public static JsonItem arrayItem(List<JsonItem> children) {
        JsonItem item = new JsonItem(JsonItemType.Array);
        item.setChildren(new ArrayList<>(children));
        return item;
    }

    /**
     * Creates a JsonItem for an object.
     *
     * @param children the child items
     * @return a new JsonItem representing the object
     */
    public static JsonItem objectItem(List<JsonItem> children) {
        JsonItem item = new JsonItem(JsonItemType.Object);
        item.setChildren(new ArrayList<>(children));
        return item;
    }

    /**
     * Escapes special characters in a string for JSON output.
     *
     * @param s the string to escape
     * @return the escaped string
     */
    private static String escapeString(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
