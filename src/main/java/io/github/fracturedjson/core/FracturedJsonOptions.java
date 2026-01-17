package io.github.fracturedjson.core;

/**
 * Configuration options for JSON formatting.
 * <p>
 * This class contains all settings that control how JSON output is formatted,
 * including line lengths, indentation, spacing, comment handling, and more.
 * <p>
 * Instances are immutable and created using the {@link Builder} pattern.
 */
public class FracturedJsonOptions {
    private final EolStyle jsonEolStyle;
    private final int maxTotalLineLength;
    private final int maxInlineComplexity;
    private final int maxCompactArrayComplexity;
    private final int maxTableRowComplexity;
    private final int maxPropNamePadding;
    private final boolean colonBeforePropNamePadding;
    private final TableCommaPlacement tableCommaPlacement;
    private final int minCompactArrayRowItems;
    private final int alwaysExpandDepth;
    private final boolean nestedBracketPadding;
    private final boolean simpleBracketPadding;
    private final boolean colonPadding;
    private final boolean commaPadding;
    private final boolean commentPadding;
    private final NumberListAlignment numberListAlignment;
    private final int indentSpaces;
    private final boolean useTabToIndent;
    private final String prefixString;
    private final CommentPolicy commentPolicy;
    private final boolean preserveBlankLines;
    private final boolean allowTrailingCommas;

    private FracturedJsonOptions(Builder builder) {
        this.jsonEolStyle = builder.jsonEolStyle;
        this.maxTotalLineLength = builder.maxTotalLineLength;
        this.maxInlineComplexity = builder.maxInlineComplexity;
        this.maxCompactArrayComplexity = builder.maxCompactArrayComplexity;
        this.maxTableRowComplexity = builder.maxTableRowComplexity;
        this.maxPropNamePadding = builder.maxPropNamePadding;
        this.colonBeforePropNamePadding = builder.colonBeforePropNamePadding;
        this.tableCommaPlacement = builder.tableCommaPlacement;
        this.minCompactArrayRowItems = builder.minCompactArrayRowItems;
        this.alwaysExpandDepth = builder.alwaysExpandDepth;
        this.nestedBracketPadding = builder.nestedBracketPadding;
        this.simpleBracketPadding = builder.simpleBracketPadding;
        this.colonPadding = builder.colonPadding;
        this.commaPadding = builder.commaPadding;
        this.commentPadding = builder.commentPadding;
        this.numberListAlignment = builder.numberListAlignment;
        this.indentSpaces = builder.indentSpaces;
        this.useTabToIndent = builder.useTabToIndent;
        this.prefixString = builder.prefixString;
        this.commentPolicy = builder.commentPolicy;
        this.preserveBlankLines = builder.preserveBlankLines;
        this.allowTrailingCommas = builder.allowTrailingCommas;
    }

    /**
     * Returns a new instance with recommended default settings.
     *
     * @return a new FracturedJsonOptions with defaults
     */
    public static FracturedJsonOptions recommended() {
        return new Builder().build();
    }

    /**
     * Creates a new builder for FracturedJsonOptions.
     *
     * @return a new Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    // Getters

    /**
     * Controls what sort of line endings to use.
     */
    public EolStyle getJsonEolStyle() {
        return jsonEolStyle;
    }

    /**
     * Maximum length of a text row before the content is considered complex enough to expand.
     */
    public int getMaxTotalLineLength() {
        return maxTotalLineLength;
    }

    /**
     * Maximum nesting depth for elements to be inlined on a single line.
     */
    public int getMaxInlineComplexity() {
        return maxInlineComplexity;
    }

    /**
     * Maximum complexity for compact multi-line array formatting.
     */
    public int getMaxCompactArrayComplexity() {
        return maxCompactArrayComplexity;
    }

    /**
     * Maximum complexity for table-formatted rows.
     */
    public int getMaxTableRowComplexity() {
        return maxTableRowComplexity;
    }

    /**
     * Maximum padding to add after property names for alignment.
     */
    public int getMaxPropNamePadding() {
        return maxPropNamePadding;
    }

    /**
     * If true, the colon comes before the property name padding.
     */
    public boolean isColonBeforePropNamePadding() {
        return colonBeforePropNamePadding;
    }

    /**
     * Controls where commas are placed in table-formatted elements.
     */
    public TableCommaPlacement getTableCommaPlacement() {
        return tableCommaPlacement;
    }

    /**
     * Minimum number of items per row in compact array formatting.
     */
    public int getMinCompactArrayRowItems() {
        return minCompactArrayRowItems;
    }

    /**
     * Depth at which to always expand elements regardless of complexity.
     * Use -1 to disable.
     */
    public int getAlwaysExpandDepth() {
        return alwaysExpandDepth;
    }

    /**
     * Whether to add spaces inside brackets of nested structures.
     */
    public boolean isNestedBracketPadding() {
        return nestedBracketPadding;
    }

    /**
     * Whether to add spaces inside brackets of simple structures.
     */
    public boolean isSimpleBracketPadding() {
        return simpleBracketPadding;
    }

    /**
     * Whether to add space after colons.
     */
    public boolean isColonPadding() {
        return colonPadding;
    }

    /**
     * Whether to add space after commas.
     */
    public boolean isCommaPadding() {
        return commaPadding;
    }

    /**
     * Whether to add space around comments.
     */
    public boolean isCommentPadding() {
        return commentPadding;
    }

    /**
     * How lists or columns of numbers should be aligned.
     */
    public NumberListAlignment getNumberListAlignment() {
        return numberListAlignment;
    }

    /**
     * Number of spaces to use for each indentation level.
     */
    public int getIndentSpaces() {
        return indentSpaces;
    }

    /**
     * Whether to use tabs instead of spaces for indentation.
     */
    public boolean isUseTabToIndent() {
        return useTabToIndent;
    }

    /**
     * String to prefix each line with (e.g., for embedding in code).
     */
    public String getPrefixString() {
        return prefixString;
    }

    /**
     * Policy for handling comments in the input.
     */
    public CommentPolicy getCommentPolicy() {
        return commentPolicy;
    }

    /**
     * Whether to preserve blank lines from the input.
     */
    public boolean isPreserveBlankLines() {
        return preserveBlankLines;
    }

    /**
     * Whether to allow trailing commas in arrays and objects.
     */
    public boolean isAllowTrailingCommas() {
        return allowTrailingCommas;
    }

    /**
     * Builder for creating FracturedJsonOptions instances.
     */
    public static class Builder {
        private EolStyle jsonEolStyle = EolStyle.Default;
        private int maxTotalLineLength = 120;
        private int maxInlineComplexity = 2;
        private int maxCompactArrayComplexity = 2;
        private int maxTableRowComplexity = 2;
        private int maxPropNamePadding = 16;
        private boolean colonBeforePropNamePadding = false;
        private TableCommaPlacement tableCommaPlacement = TableCommaPlacement.BeforePaddingExceptNumbers;
        private int minCompactArrayRowItems = 3;
        private int alwaysExpandDepth = -1;
        private boolean nestedBracketPadding = true;
        private boolean simpleBracketPadding = false;
        private boolean colonPadding = true;
        private boolean commaPadding = true;
        private boolean commentPadding = true;
        private NumberListAlignment numberListAlignment = NumberListAlignment.Decimal;
        private int indentSpaces = 4;
        private boolean useTabToIndent = false;
        private String prefixString = "";
        private CommentPolicy commentPolicy = CommentPolicy.TreatAsError;
        private boolean preserveBlankLines = false;
        private boolean allowTrailingCommas = false;

        /**
         * Sets the EOL style.
         */
        public Builder jsonEolStyle(EolStyle jsonEolStyle) {
            this.jsonEolStyle = jsonEolStyle;
            return this;
        }

        /**
         * Sets the maximum total line length.
         */
        public Builder maxTotalLineLength(int maxTotalLineLength) {
            this.maxTotalLineLength = maxTotalLineLength;
            return this;
        }

        /**
         * Sets the maximum inline complexity.
         */
        public Builder maxInlineComplexity(int maxInlineComplexity) {
            this.maxInlineComplexity = maxInlineComplexity;
            return this;
        }

        /**
         * Sets the maximum compact array complexity.
         */
        public Builder maxCompactArrayComplexity(int maxCompactArrayComplexity) {
            this.maxCompactArrayComplexity = maxCompactArrayComplexity;
            return this;
        }

        /**
         * Sets the maximum table row complexity.
         */
        public Builder maxTableRowComplexity(int maxTableRowComplexity) {
            this.maxTableRowComplexity = maxTableRowComplexity;
            return this;
        }

        /**
         * Sets the maximum property name padding.
         */
        public Builder maxPropNamePadding(int maxPropNamePadding) {
            this.maxPropNamePadding = maxPropNamePadding;
            return this;
        }

        /**
         * Sets whether colon comes before property name padding.
         */
        public Builder colonBeforePropNamePadding(boolean colonBeforePropNamePadding) {
            this.colonBeforePropNamePadding = colonBeforePropNamePadding;
            return this;
        }

        /**
         * Sets the table comma placement.
         */
        public Builder tableCommaPlacement(TableCommaPlacement tableCommaPlacement) {
            this.tableCommaPlacement = tableCommaPlacement;
            return this;
        }

        /**
         * Sets the minimum compact array row items.
         */
        public Builder minCompactArrayRowItems(int minCompactArrayRowItems) {
            this.minCompactArrayRowItems = minCompactArrayRowItems;
            return this;
        }

        /**
         * Sets the always expand depth.
         */
        public Builder alwaysExpandDepth(int alwaysExpandDepth) {
            this.alwaysExpandDepth = alwaysExpandDepth;
            return this;
        }

        /**
         * Sets whether to use nested bracket padding.
         */
        public Builder nestedBracketPadding(boolean nestedBracketPadding) {
            this.nestedBracketPadding = nestedBracketPadding;
            return this;
        }

        /**
         * Sets whether to use simple bracket padding.
         */
        public Builder simpleBracketPadding(boolean simpleBracketPadding) {
            this.simpleBracketPadding = simpleBracketPadding;
            return this;
        }

        /**
         * Sets whether to use colon padding.
         */
        public Builder colonPadding(boolean colonPadding) {
            this.colonPadding = colonPadding;
            return this;
        }

        /**
         * Sets whether to use comma padding.
         */
        public Builder commaPadding(boolean commaPadding) {
            this.commaPadding = commaPadding;
            return this;
        }

        /**
         * Sets whether to use comment padding.
         */
        public Builder commentPadding(boolean commentPadding) {
            this.commentPadding = commentPadding;
            return this;
        }

        /**
         * Sets the number list alignment.
         */
        public Builder numberListAlignment(NumberListAlignment numberListAlignment) {
            this.numberListAlignment = numberListAlignment;
            return this;
        }

        /**
         * Sets the number of indent spaces.
         */
        public Builder indentSpaces(int indentSpaces) {
            this.indentSpaces = indentSpaces;
            return this;
        }

        /**
         * Sets whether to use tabs to indent.
         */
        public Builder useTabToIndent(boolean useTabToIndent) {
            this.useTabToIndent = useTabToIndent;
            return this;
        }

        /**
         * Sets the prefix string.
         */
        public Builder prefixString(String prefixString) {
            this.prefixString = prefixString;
            return this;
        }

        /**
         * Sets the comment policy.
         */
        public Builder commentPolicy(CommentPolicy commentPolicy) {
            this.commentPolicy = commentPolicy;
            return this;
        }

        /**
         * Sets whether to preserve blank lines.
         */
        public Builder preserveBlankLines(boolean preserveBlankLines) {
            this.preserveBlankLines = preserveBlankLines;
            return this;
        }

        /**
         * Sets whether to allow trailing commas.
         */
        public Builder allowTrailingCommas(boolean allowTrailingCommas) {
            this.allowTrailingCommas = allowTrailingCommas;
            return this;
        }

        /**
         * Builds a new FracturedJsonOptions instance with the configured settings.
         *
         * @return a new FracturedJsonOptions instance
         */
        public FracturedJsonOptions build() {
            return new FracturedJsonOptions(this);
        }
    }
}
