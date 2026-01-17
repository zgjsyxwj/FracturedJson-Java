# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**FracturedJson-Java** is a Java port of FracturedJson, a JSON formatter that produces human-readable output with:
- Intelligent line breaks based on complexity
- Table-like alignment for structured data
- Optional comment preservation (JSONC support)
- Configurable formatting options

This is a port from the Kotlin version located at: `D:\IdeaProjects\FracturedJson-Kotlin`

## Build System

### Maven Commands

**Build the project:**
```bash
mvn clean install
```

**Compile only:**
```bash
mvn compile
```

**Run tests:**
```bash
mvn test
```

**Run a single test:**
```bash
mvn test -Dtest=ClassName#methodName
```

**Generate Javadoc:**
```bash
mvn javadoc:javadoc
```

**Package JAR:**
```bash
mvn package
```

### Project Configuration

- **Java Version**: 21
- **Build Tool**: Maven
- **Group ID**: `io.github.fracturedjson`
- **Artifact ID**: `fractured-json-java`
- **Version**: 1.0.0-SNAPSHOT

### Dependencies

**Optional Runtime:**
- Jackson Databind 2.18.2 (for Jackson integration)

**Test:**
- JUnit Jupiter 5.10.2
- AssertJ 3.26.3

## Project Architecture

### Package Structure

```
io.github.fracturedjson/
├── core/                           # Core data models and configuration
│   ├── CommentPolicy.java          # Enum: TreatAsError, Remove, Preserve
│   ├── EolStyle.java               # Enum: Default, Crlf, Lf
│   ├── FracturedJsonException.java # Custom exception with position tracking
│   ├── FracturedJsonOptions.java   # Immutable config with Builder pattern
│   ├── InputPosition.java          # Record: index, row, column
│   ├── JsonItem.java               # Main data model for JSON elements
│   ├── JsonItemType.java           # Enum: 10 types (primitives + comments)
│   ├── NumberListAlignment.java    # Enum: Left, Right, Decimal, Normalize
│   └── TableCommaPlacement.java    # Enum: comma placement in tables
│
├── formatting/                     # Formatting infrastructure
│   ├── BracketPaddingType.java     # Internal enum: Empty, Simple, Complex
│   ├── FormattingBuffer.java       # Interface for output buffering
│   ├── NullBuffer.java             # No-op buffer implementation
│   ├── PaddedFormattingTokens.java # Pre-computed formatting strings
│   ├── StringBuilderBuffer.java    # StringBuilder-based buffer
│   ├── TableColumnType.java        # Internal enum for table columns
│   ├── TableTemplate.java          # Table layout engine
│   └── WriterBuffer.java           # Writer-based buffer
│
├── parser/                         # JSON parsing with comment support
│   ├── Parser.java                 # Main parser class
│   └── tokenizing/                 # Tokenizer components
│       ├── JsonToken.java          # Record: type, text, position
│       ├── ScannerState.java       # Tokenizer state management
│       ├── TokenScanner.java       # Main tokenizer
│       └── TokenType.java          # Enum: 15 token types
│
└── jackson/                        # Jackson integration (TO BE IMPLEMENTED)
    ├── JsonNodeConverter.java      # JsonNode → JsonItem converter
    └── JacksonFormatter.java       # High-level Jackson integration
```

### Core Components

#### 1. **JsonItem** (Main Data Model)

The central data structure representing any JSON element:

**Properties:**
- `type`: JsonItemType (Null, False, True, String, Number, Object, Array, comments, BlankLine)
- `name`: Property name (for object properties)
- `value`: Text representation (for primitives)
- `children`: List<JsonItem> (for containers)
- `inputPosition`: Location in original input
- Comment properties: `prefixComment`, `middleComment`, `postfixComment`
- Measurement properties: `complexity`, `nameLength`, `valueLength`, `minimumTotalLength`

**Key Methods:**
- Static factories: `nullItem()`, `booleanItem()`, `stringItem()`, `numberItem()`, `arrayItem()`, `objectItem()`
- Internal `escapeString()` for JSON string escaping

**Complexity Calculation:**
- Primitives: complexity = 0
- Containers: complexity = max(child complexity) + 1
- Used to decide inline vs. expanded formatting

#### 2. **FracturedJsonOptions** (Configuration)

Immutable configuration class with Builder pattern.

**22 Configuration Properties:**

Layout Control:
- `maxTotalLineLength` (default: 120) - Line length threshold
- `maxInlineComplexity` (default: 2) - Max nesting for inline format
- `maxCompactArrayComplexity` (default: 2) - Max complexity for compact arrays
- `maxTableRowComplexity` (default: 2) - Max complexity for table rows
- `alwaysExpandDepth` (default: -1) - Force expansion at depth (-1 = disabled)

Spacing & Indentation:
- `indentSpaces` (default: 4) - Spaces per indent level
- `useTabToIndent` (default: false) - Use tabs instead of spaces
- `colonPadding` (default: true) - Space after colons
- `commaPadding` (default: true) - Space after commas
- `commentPadding` (default: true) - Space around comments
- `nestedBracketPadding` (default: true) - Space inside nested brackets
- `simpleBracketPadding` (default: false) - Space inside simple brackets

Property Alignment:
- `maxPropNamePadding` (default: 16) - Max padding for property names
- `colonBeforePropNamePadding` (default: false) - Colon placement

Number Formatting:
- `numberListAlignment` (default: Decimal) - How to align number columns

Table Formatting:
- `tableCommaPlacement` (default: BeforePaddingExceptNumbers)
- `minCompactArrayRowItems` (default: 3) - Min items per row in compact arrays

Special Features:
- `commentPolicy` (default: TreatAsError) - Comment handling
- `preserveBlankLines` (default: false) - Keep blank lines from input
- `allowTrailingCommas` (default: false) - Allow trailing commas
- `prefixString` (default: "") - Prefix for each line
- `jsonEolStyle` (default: Default) - Line ending style

**Usage:**
```java
FracturedJsonOptions options = FracturedJsonOptions.builder()
    .maxTotalLineLength(80)
    .commentPolicy(CommentPolicy.Preserve)
    .numberListAlignment(NumberListAlignment.Right)
    .build();
```

#### 3. **Parser** (JSON → JsonItem Tree)

Converts JSON text (with optional comments) into JsonItem trees.

**Features:**
- Standard JSON parsing
- JSONC support (line/block comments)
- Blank line preservation
- Trailing comma support
- Comment attachment (prefix/middle/postfix)
- Detailed error messages with position tracking

**Architecture:**
- Uses **TokenScanner** to produce token stream
- State machine for arrays (CommaStatus enum)
- State machine for objects (ObjectPhase enum)
- Comment attachment heuristics (same-line postfix, etc.)

**Key Methods:**
- `parse(String)` / `parse(File)` / `parse(Reader)` → List<JsonItem>
- `parseTopLevel()` - Main parsing loop
- `parseArray()` / `parseObject()` - Container parsing with state machines
- `parseSimple()` - Primitive value parsing
- Comment handling: `handleComment()`, `attachPrefixComments()`, `attachMiddleComments()`

#### 4. **TokenScanner** (Text → Tokens)

Lexical analyzer that converts JSON text to tokens.

**Supported Syntax:**
- All standard JSON tokens
- Line comments (`//`)
- Block comments (`/* */`)
- Blank lines
- Proper number format validation
- Unicode escape sequences (`\uXXXX`)

**Implementation:**
- Iterator-based design (lazy evaluation)
- Character lookahead for `\r\n` handling
- Number state machine (NumberPhase enum) for strict validation
- String escape handling with validation

**Key Classes:**
- `TokenScanner` - Main scanner with static scan methods
- `JsonToken` - Record (type, text, inputPosition)
- `ScannerState` - Tracks position, buffers tokens
- `TokenType` - 15 types (structural + values + comments)

#### 5. **Formatter** (JsonItem → Formatted Output)

**STATUS: NOT YET IMPLEMENTED** (~860 lines in Kotlin version)

The core formatting engine that converts JsonItem trees to formatted JSON strings.

**Formatting Strategies** (decision hierarchy):
1. **Inline**: Single-line format for simple structures
   - Check: complexity ≤ maxInlineComplexity && length ≤ available
2. **Compact Multiline**: Multi-row, single-column for arrays
   - Check: array with ≥ minCompactArrayRowItems, simple elements
3. **Table**: Aligned columns for uniform structures
   - Check: uniform properties, complexity ≤ maxTableRowComplexity
4. **Expanded**: Full multiline with indentation (fallback)

**Key Algorithms:**
- `computeItemLengths()` - Recursive measurement of all items
- `formatValue()` - Main formatting dispatcher
- `formatInline()` / `formatCompactMultiline()` / `formatTable()` / `formatExpanded()`
- `calculatePropertyNamePadding()` - Alignment calculation
- Comment positioning with newline awareness

### Formatting Infrastructure

#### FormattingBuffer System

Interface-based design for flexible output:

**Interface:** `FormattingBuffer`
- `add(String)` / `add(String...)` - Append content
- `spaces(int)` - Add spaces
- `endLine(String)` - End line with EOL string (trims trailing whitespace)
- `flush()` - Finish buffering

**Implementations:**
- `StringBuilderBuffer` - Accumulates to String (most common)
- `WriterBuffer` - Writes directly to java.io.Writer
- `NullBuffer` - No-op for measurement only

All buffers automatically trim trailing whitespace before line breaks.

#### PaddedFormattingTokens

Pre-computes and caches formatting strings based on options:

**Token Strings:**
- `comma`, `colon`, `comment` - With configurable padding
- `eol` - Platform-specific or configured
- Bracket variants: `arrStart()`, `arrEnd()`, `objStart()`, `objEnd()` with BracketPaddingType

**Cached Strings:**
- Indent strings at each depth level (lazy generation)
- Multiple bracket padding styles (Empty, Simple, Complex)

**Length Calculation:**
- All tokens have corresponding `*Len` properties
- Supports custom string length functions (for Unicode/East Asian chars)

#### TableTemplate

Sophisticated table layout engine:

**Measurement:**
- `measureTableRoot()` - Analyzes container for table compatibility
- Tracks: name lengths, value lengths, comment lengths
- Recursive measurement for nested structures

**Fitting Algorithm:**
- `tryToFit(maxLength)` - Iteratively reduces complexity until fits
- Prunes nested formatting levels as needed

**Number Formatting:**
- `formatNumber()` - Handles all 4 alignment modes
- Decimal alignment with left/right padding calculation
- Normalization with fallback to left alignment

**Column Types:**
- Classifies columns: Unknown, Simple, Number, Array, Object, Mixed
- Merges types across rows, becomes Mixed if incompatible

### Key Algorithms

#### Complexity Calculation

Used throughout to decide formatting strategies:

```
complexity(primitive) = 0
complexity(container) = 1 + max(child.complexity for child in children)
```

Examples:
- `42` → complexity 0
- `[1, 2, 3]` → complexity 1
- `[1, [2, 3]]` → complexity 2
- `{"a": {"b": 1}}` → complexity 2

#### Comment Attachment

Three attachment modes:

1. **Prefix Comments**: Unattached comments before a value
   - Collected and attached when next element is parsed
   - Multiple comments joined with spaces

2. **Middle Comments**: Between property name and value
   - Only in objects, between `:` and value
   - Tracked with `middleCommentHasNewline` flag
   - Line comments force full expansion

3. **Postfix Comments**: After value on same line
   - Heuristic: same line number
   - Only line comments, not block comments

#### String Length Function

Supports custom length calculation for proper Unicode handling:

- Default: `String::length` (Java char count)
- Can provide custom: `str -> calculateDisplayWidth(str)`
- East Asian wide characters may need special handling
- Used throughout measurement phase

## Implementation Status

### ✅ Completed

- **Project Structure**: Maven pom.xml, directory layout
- **Core Data Models**: All enums, JsonItem, FracturedJsonOptions, InputPosition, Exception
- **Formatting Infrastructure**: All buffer implementations, PaddedFormattingTokens, TableTemplate
- **Parser System**: Complete TokenScanner and Parser with full JSONC support
- **Foundation**: ~70% of codebase ported and functional

### ⏳ To Be Implemented

**Critical (Required for basic functionality):**
1. **Formatter class** (~860 lines)
   - Core formatting engine
   - All 4 formatting strategies
   - Comment positioning
   - Length calculation phase
   - Reference Kotlin: `D:\IdeaProjects\FracturedJson-Kotlin\src\main\kotlin\io\github\fracturedjson\core\Formatter.kt`

**Important (For Jackson integration):**
2. **JsonNodeConverter** - Convert Jackson JsonNode to JsonItem
3. **JacksonFormatter** - High-level API for Jackson users

**Nice to Have:**
4. **Test Suite** - Port 25 test files from Kotlin version
5. **README.md** - User-facing documentation with examples
6. **Additional Formatters** - minify() method, specialized outputs

## Development Guidelines

### Code Style

- Use Java 21 features: records, pattern matching, switch expressions
- Prefer immutability where possible (FracturedJsonOptions is immutable)
- Use Builder pattern for complex configuration
- Package-private for internal classes (BracketPaddingType, TableTemplate, etc.)

### Error Handling

- Use `FracturedJsonException` for all JSON-related errors
- Include `InputPosition` in exceptions for helpful error messages
- Use factory method: `FracturedJsonException.create(message, position)`

### Testing

When implementing tests:
- Use JUnit 5 Jupiter
- Use AssertJ for fluent assertions
- Port test cases from Kotlin version (same test scenarios)
- Test file location: `src/test/java/io/github/fracturedjson/`

### Porting from Kotlin

**Common Translations:**
- Data classes → Records (immutable) or POJOs with getters/setters
- Extension functions → Static utility methods
- `object` → Final class with private constructor + static methods
- Sequences → Iterators or Streams (iterators preferred for parsing)
- `apply`/`also` blocks → Builder pattern or direct calls
- Nullable types → Optional<T> or null with Javadoc
- `when` expressions → Switch expressions
- String templates → String.format() or concatenation

**Kotlin-specific features to replace:**
- Delegation (`by lazy`) → Manual lazy initialization
- Destructuring → Manual variable assignment
- Extension properties → Static getter methods
- Operator overloading → Explicit method names

## Key Design Patterns

1. **Builder Pattern**: FracturedJsonOptions configuration
2. **Strategy Pattern**: Multiple FormattingBuffer implementations
3. **State Machine**: Parser (CommaStatus, ObjectPhase), TokenScanner (NumberPhase)
4. **Iterator Pattern**: TokenScanner (lazy token generation)
5. **Template Method**: TableTemplate (measurement + fitting)
6. **Null Object**: NullBuffer for measurement-only scenarios

## Performance Considerations

- **Lazy Evaluation**: TokenScanner uses Iterator, not full List
- **Caching**: PaddedFormattingTokens caches indent strings
- **Immutability**: FracturedJsonOptions is immutable (safe to share)
- **Complexity Pruning**: TableTemplate iteratively reduces complexity to fit
- **Measurement Phase**: Single pass to calculate all lengths before formatting

## Future Enhancements

- **kotlinx.serialization integration** (Kotlin-only, skip for Java)
- **Async API** (could add CompletableFuture variants)
- **Stream API** (format from InputStream, write to OutputStream)
- **DSL for configuration** (could add fluent API beyond Builder)
- **Custom formatters** (plugin system for specialized output formats)

## Related Files

- **Kotlin Source**: `D:\IdeaProjects\FracturedJson-Kotlin` (reference implementation)
- **User's Global Config**: `C:\Users\17717\.claude\CLAUDE.md` (test preferences)

## Quick Reference

**Create formatted JSON:**
```java
// Once Formatter is implemented:
Parser parser = new Parser(FracturedJsonOptions.recommended());
List<JsonItem> items = parser.parse(jsonString);
Formatter formatter = new Formatter(FracturedJsonOptions.recommended());
String formatted = formatter.format(items);
```

**With Jackson (once implemented):**
```java
JsonNode node = objectMapper.readTree(jsonString);
String formatted = JacksonFormatter.format(node, options);
```

**Parse JSONC:**
```java
FracturedJsonOptions options = FracturedJsonOptions.builder()
    .commentPolicy(CommentPolicy.Preserve)
    .preserveBlankLines(true)
    .build();
Parser parser = new Parser(options);
List<JsonItem> items = parser.parse(jsoncString);
```
