package io.github.fracturedjson.formatting;

import io.github.fracturedjson.core.JsonItem;
import io.github.fracturedjson.core.JsonItemType;
import io.github.fracturedjson.core.NumberListAlignment;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages spacing and alignment information for formatting JSON as tables.
 * <p>
 * This class measures JSON items and calculates optimal column widths for
 * table-style formatting. It supports recursive measurement for nested structures.
 */
public class TableTemplate {
    private final PaddedFormattingTokens pads;
    private final NumberListAlignment numberListAlignment;

    /** Property name identifier for this template position */
    public String locationInParent = "";

    /** Column type based on the values seen */
    public TableColumnType type = TableColumnType.Unknown;

    /** Number of rows measured by this template */
    public int rowCount = 0;

    /** Maximum length of property names */
    public int nameLength = 0;

    /** Minimum name padding to apply */
    public int nameMinimum = 0;

    /** Maximum value length seen */
    public int maxValueLength = 0;

    /** Maximum atomic (non-composite) value length */
    public int maxAtomicValueLength = 0;

    /** Prefix comment length */
    public int prefixCommentLength = 0;

    /** Middle comment length */
    public int middleCommentLength = 0;

    /** Postfix comment length */
    public int postfixCommentLength = 0;

    /** Combined child template lengths for complex types */
    public int compositeValueLength = 0;

    /** Complete template width including all components */
    public int totalLength = 0;

    /** Sub-templates for nested objects/arrays */
    public List<TableTemplate> children = new ArrayList<>();

    // Number formatting fields
    private int maxIntegralDigits = 0;
    private int maxFractionalDigits = 0;
    private boolean hasExponential = false;
    private boolean hasDecimalPoint = false;

    /**
     * Creates a new TableTemplate.
     *
     * @param pads the padding tokens to use
     * @param numberListAlignment the number alignment strategy
     */
    public TableTemplate(PaddedFormattingTokens pads, NumberListAlignment numberListAlignment) {
        this.pads = pads;
        this.numberListAlignment = numberListAlignment;
    }

    /**
     * Analyzes objects/arrays for table formatting.
     *
     * @param tableRoot the root item to measure
     * @param recursive whether to recursively measure nested structures
     */
    public void measureTableRoot(JsonItem tableRoot, boolean recursive) {
        for (JsonItem child : tableRoot.getChildren()) {
            JsonItemType childType = child.getType();
            if (childType == JsonItemType.BlankLine ||
                childType == JsonItemType.LineComment ||
                childType == JsonItemType.BlockComment) {
                continue;
            }
            measureRowSegment(child, recursive);
        }
        pruneAndRecompute(Integer.MAX_VALUE);
    }

    /**
     * Tries to fit the template within the given maximum length.
     * Repeatedly drops inner formatting and recomputes until fit.
     *
     * @param maximumLength the maximum allowed length
     * @return true if the template fits, false otherwise
     */
    public boolean tryToFit(int maximumLength) {
        if (totalLength <= maximumLength) {
            return true;
        }

        int complexity = getTemplateComplexity();
        while (complexity > 0 && totalLength > maximumLength) {
            complexity--;
            pruneAndRecompute(complexity);
        }

        return totalLength <= maximumLength;
    }

    /**
     * Formats a number with appropriate alignment to the buffer.
     *
     * @param buffer the buffer to write to
     * @param item the item containing the number
     * @param commaBeforePadType the comma/padding string to use
     */
    public void formatNumber(FormattingBuffer buffer, JsonItem item, String commaBeforePadType) {
        String value = item.getValue();
        int fieldWidth = getNumberFieldWidth();

        switch (numberListAlignment) {
            case Left -> {
                buffer.add(value);
                buffer.add(commaBeforePadType);
                buffer.spaces(fieldWidth - value.length());
            }
            case Right -> {
                buffer.spaces(fieldWidth - value.length());
                buffer.add(value);
                buffer.add(commaBeforePadType);
            }
            case Decimal -> {
                int[] padding = calculateDecimalPadding(value, fieldWidth);
                buffer.spaces(padding[0]);
                buffer.add(value);
                buffer.add(commaBeforePadType);
                buffer.spaces(padding[1]);
            }
            case Normalize -> {
                // Try to normalize, fall back to left alignment
                String normalized = tryNormalizeNumber(value);
                if (normalized != null) {
                    buffer.spaces(fieldWidth - normalized.length());
                    buffer.add(normalized);
                    buffer.add(commaBeforePadType);
                } else {
                    buffer.add(value);
                    buffer.add(commaBeforePadType);
                    buffer.spaces(fieldWidth - value.length());
                }
            }
        }
    }

    /**
     * Calculates the maximum unsplittable item size.
     *
     * @return the atomic item size
     */
    public int atomicItemSize() {
        return Math.max(maxAtomicValueLength, compositeValueLength) +
               nameLength + prefixCommentLength + middleCommentLength + postfixCommentLength;
    }

    /**
     * Updates template measurements for individual row segments.
     */
    private void measureRowSegment(JsonItem rowSegment, boolean recursive) {
        rowCount++;

        // Update lengths
        nameLength = Math.max(nameLength, rowSegment.getNameLength());
        prefixCommentLength = Math.max(prefixCommentLength, rowSegment.getPrefixCommentLength());
        middleCommentLength = Math.max(middleCommentLength, rowSegment.getMiddleCommentLength());
        postfixCommentLength = Math.max(postfixCommentLength, rowSegment.getPostfixCommentLength());

        // Determine and update column type
        TableColumnType itemType = classifyType(rowSegment);
        type = mergeTypes(type, itemType);

        switch (rowSegment.getType()) {
            case Number -> {
                maxValueLength = Math.max(maxValueLength, rowSegment.getValueLength());
                maxAtomicValueLength = Math.max(maxAtomicValueLength, rowSegment.getValueLength());
                analyzeNumber(rowSegment.getValue());
            }
            case Array, Object -> {
                if (recursive && !rowSegment.getChildren().isEmpty()) {
                    measureChildren(rowSegment, recursive);
                } else {
                    maxValueLength = Math.max(maxValueLength, rowSegment.getValueLength());
                    maxAtomicValueLength = Math.max(maxAtomicValueLength, rowSegment.getValueLength());
                }
            }
            default -> {
                maxValueLength = Math.max(maxValueLength, rowSegment.getValueLength());
                maxAtomicValueLength = Math.max(maxAtomicValueLength, rowSegment.getValueLength());
            }
        }
    }

    /**
     * Measures children of a composite item and updates child templates.
     */
    private void measureChildren(JsonItem parent, boolean recursive) {
        List<JsonItem> parentChildren = parent.getChildren();
        for (int index = 0; index < parentChildren.size(); index++) {
            JsonItem child = parentChildren.get(index);
            JsonItemType childType = child.getType();

            if (childType == JsonItemType.BlankLine ||
                childType == JsonItemType.LineComment ||
                childType == JsonItemType.BlockComment) {
                continue;
            }

            String location = parent.getType() == JsonItemType.Object ?
                             child.getName() : String.valueOf(index);

            TableTemplate childTemplate = children.stream()
                .filter(t -> t.locationInParent.equals(location))
                .findFirst()
                .orElse(null);

            if (childTemplate == null) {
                childTemplate = new TableTemplate(pads, numberListAlignment);
                childTemplate.locationInParent = location;
                children.add(childTemplate);
            }

            childTemplate.measureRowSegment(child, recursive);
        }
    }

    /**
     * Removes incompatible sub-templates and recalculates lengths.
     */
    private void pruneAndRecompute(int maxAllowedComplexity) {
        // Prune children that exceed complexity
        children.removeIf(child -> child.getTemplateComplexity() > maxAllowedComplexity);

        // Recursively prune child templates
        for (TableTemplate child : children) {
            child.pruneAndRecompute(maxAllowedComplexity);
        }

        // Recalculate composite value length
        if (children.isEmpty()) {
            compositeValueLength = 0;
        } else {
            int childLengths = children.stream().mapToInt(c -> c.totalLength).sum();
            int separators = (children.size() - 1) * pads.commaLen;
            int brackets = switch (type) {
                case Array -> pads.arrStartLen() + pads.arrEndLen();
                case Object -> pads.objStartLen() + pads.objEndLen();
                default -> 0;
            };
            compositeValueLength = childLengths + separators + brackets;
        }

        // Calculate total length
        totalLength = calculateTotalLength();
    }

    /**
     * Calculates the template complexity (nesting depth).
     */
    private int getTemplateComplexity() {
        if (children.isEmpty()) {
            return 0;
        }
        return 1 + children.stream()
            .mapToInt(TableTemplate::getTemplateComplexity)
            .max()
            .orElse(0);
    }

    /**
     * Gets the field width for number formatting.
     */
    private int getNumberFieldWidth() {
        return switch (numberListAlignment) {
            case Normalize -> hasExponential ? maxValueLength :
                            maxIntegralDigits + (hasDecimalPoint ? 1 + maxFractionalDigits : 0);
            default -> maxValueLength;
        };
    }

    /**
     * Calculates the total length of this template.
     */
    private int calculateTotalLength() {
        int valueLen = Math.max(maxAtomicValueLength, compositeValueLength);
        return nameLength + prefixCommentLength + middleCommentLength +
               valueLen + postfixCommentLength +
               (nameLength > 0 ? pads.colonLen : 0);
    }

    /**
     * Classifies the type of an item for column typing.
     */
    private TableColumnType classifyType(JsonItem item) {
        return switch (item.getType()) {
            case Null, True, False, String -> TableColumnType.Simple;
            case Number -> TableColumnType.Number;
            case Array -> TableColumnType.Array;
            case Object -> TableColumnType.Object;
            default -> TableColumnType.Unknown;
        };
    }

    /**
     * Merges two column types, returning Mixed if incompatible.
     */
    private TableColumnType mergeTypes(TableColumnType existing, TableColumnType incoming) {
        if (existing == TableColumnType.Unknown) {
            return incoming;
        }
        if (existing == incoming) {
            return existing;
        }
        if ((existing == TableColumnType.Simple && incoming == TableColumnType.Number) ||
            (existing == TableColumnType.Number && incoming == TableColumnType.Simple)) {
            return TableColumnType.Mixed;
        }
        return TableColumnType.Mixed;
    }

    /**
     * Analyzes a number string for alignment purposes.
     */
    private void analyzeNumber(String value) {
        String lowerValue = value.toLowerCase();

        if (lowerValue.contains("e")) {
            hasExponential = true;
            return;
        }

        int dotIndex = value.indexOf('.');
        if (dotIndex >= 0) {
            hasDecimalPoint = true;
            int integral = dotIndex;
            int fractional = value.length() - dotIndex - 1;
            maxIntegralDigits = Math.max(maxIntegralDigits, integral);
            maxFractionalDigits = Math.max(maxFractionalDigits, fractional);
        } else {
            maxIntegralDigits = Math.max(maxIntegralDigits, value.length());
        }
    }

    /**
     * Calculates padding for decimal-aligned numbers.
     * Returns [leftPad, rightPad].
     */
    private int[] calculateDecimalPadding(String value, int fieldWidth) {
        int dotIndex = value.indexOf('.');
        int eIndex = value.toLowerCase().indexOf('e');

        int leftPad;
        int rightPad;

        if (eIndex >= 0) {
            // Scientific notation - align on 'e' or decimal before it
            String beforeE = value.substring(0, eIndex);
            int decBeforeE = beforeE.indexOf('.');
            int alignPoint = decBeforeE >= 0 ? decBeforeE : eIndex;
            leftPad = maxIntegralDigits - alignPoint;
            rightPad = fieldWidth - value.length() - leftPad;
        } else if (dotIndex >= 0) {
            leftPad = maxIntegralDigits - dotIndex;
            rightPad = fieldWidth - value.length() - leftPad;
        } else {
            leftPad = maxIntegralDigits - value.length();
            rightPad = fieldWidth - value.length() - leftPad;
        }

        return new int[]{Math.max(0, leftPad), Math.max(0, rightPad)};
    }

    /**
     * Tries to normalize a number to a consistent format.
     * Returns null if normalization fails.
     */
    private String tryNormalizeNumber(String value) {
        if (hasExponential) {
            return null;
        }

        try {
            double number = Double.parseDouble(value);
            if (Double.isNaN(number) || Double.isInfinite(number)) {
                return null;
            }

            String format = maxFractionalDigits > 0 ?
                          String.format("%%.%df", maxFractionalDigits) : "%.0f";

            return String.format(format, number);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
