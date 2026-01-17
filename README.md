# FracturedJson-Java

> **Note**: This is a Java port of [FracturedJson-Kotlin](https://github.com/fracturedjson/FracturedJson-Kotlin), converted and maintained using [Claude Code](https://claude.ai/code).

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Java](https://img.shields.io/badge/java-21+-orange.svg)](https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html)

A Java implementation of [FracturedJson](https://github.com/j-brooke/FracturedJson) — a JSON formatter that produces human-readable output with smart line breaks, table-like alignment, and optional comment support.

## Features

- **Smart Formatting**: Automatically chooses between inline, compact, and expanded layouts
- **Table Alignment**: Aligns similar structures like table columns for improved readability
- **Comment Support**: Preserves `//` and `/* */` comments (JSONC format)
- **Jackson Integration**: Works with Jackson ObjectMapper and JsonNode (coming soon)
- **Customizable**: Extensive options for line length, indentation, alignment, and more

## Current Implementation Status

⚠️ **This is a work-in-progress port from the Kotlin version.**

**Completed:**
- ✅ Core data models (`JsonItem`, `FracturedJsonOptions`, etc.)
- ✅ JSON parser with JSONC support (`Parser`, `TokenScanner`)
- ✅ Formatting infrastructure (`FormattingBuffer`, `TableTemplate`, etc.)

**In Progress:**
- 🚧 `Formatter` class (core formatting engine)
- 🚧 Jackson integration (`JsonNodeConverter`, `JacksonFormatter`)

**Planned:**
- ⏳ Comprehensive test suite
- ⏳ Additional convenience methods

## Usage

### With Built-in Parser (Comment Support)

```java
import io.github.fracturedjson.core.Formatter;
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.core.CommentPolicy;
import io.github.fracturedjson.core.JsonItem;
import io.github.fracturedjson.parser.Parser;
import java.util.List;

public class Example {
    public static void main(String[] args) {
        String input = """
            {
                // User information
                "name": "Alice",
                "age": 30,  /* years old */
                "scores": [95, 87, 92]
            }
            """;

        // Configure options to preserve comments
        FracturedJsonOptions options = FracturedJsonOptions.builder()
            .commentPolicy(CommentPolicy.Preserve)
            .build();

        // Parse JSON with comments
        Parser parser = new Parser(options);
        List<JsonItem> items = parser.parse(input);

        // Format the parsed JSON (Formatter implementation coming soon)
        Formatter formatter = new Formatter(options);
        String formatted = formatter.format(items);
        System.out.println(formatted);
    }
}
```

### Simple Formatting (Coming Soon)

```java
import io.github.fracturedjson.core.FracturedJsonOptions;
import io.github.fracturedjson.parser.Parser;
import io.github.fracturedjson.core.Formatter;

// Quick format with default options
String input = "{\"name\":\"Alice\",\"age\":30,\"scores\":[95,87,92]}";
String formatted = Formatter.format(input);

// With custom options
FracturedJsonOptions options = FracturedJsonOptions.builder()
    .maxTotalLineLength(80)
    .indentSpaces(2)
    .build();
String customFormatted = Formatter.format(input, options);
```

### With Jackson (Coming Soon)

```java
import io.github.fracturedjson.jackson.JacksonFormatter;
import io.github.fracturedjson.core.FracturedJsonOptions;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

ObjectMapper mapper = new ObjectMapper();
String input = "{\"name\":\"Alice\",\"age\":30,\"scores\":[95,87,92]}";

// Format a JsonNode
JsonNode node = mapper.readTree(input);
String formatted = JacksonFormatter.format(node);

// With custom options
FracturedJsonOptions options = FracturedJsonOptions.builder()
    .maxTotalLineLength(100)
    .build();
String customFormatted = JacksonFormatter.format(node, options);
```

## Example Output

Input:
```json
{"name":"Alice","age":30,"address":{"city":"Seoul","zip":"12345"},"scores":[95,87,92,88,91]}
```

Output with default options:
```json
{
    "name": "Alice",
    "age":  30,
    "address": { "city": "Seoul", "zip": "12345" },
    "scores":  [95, 87, 92, 88, 91]
}
```

Table-like alignment for arrays of objects:
```json
{
    "users": [
        { "name": "Alice",   "age": 30, "city": "Seoul"  },
        { "name": "Bob",     "age": 25, "city": "Busan"  },
        { "name": "Charlie", "age": 35, "city": "Daegu"  }
    ]
}
```

## Configuration Options

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `maxTotalLineLength` | int | 120 | Maximum line length when multiple values share a line |
| `maxInlineComplexity` | int | 2 | Nesting depth allowed for single-line arrays/objects |
| `maxCompactArrayComplexity` | int | 2 | Nesting depth for multi-row, multi-item array formatting |
| `maxTableRowComplexity` | int | 2 | Nesting depth for table-formatted array rows |
| `indentSpaces` | int | 4 | Spaces per indent level |
| `useTabToIndent` | boolean | false | Use tabs instead of spaces for indentation |
| `jsonEolStyle` | EolStyle | Default | Line break style (Lf, Crlf, or Default) |
| `nestedBracketPadding` | boolean | true | Add spaces inside brackets for nested structures |
| `simpleBracketPadding` | boolean | false | Add spaces inside brackets for simple values |
| `colonPadding` | boolean | true | Include space after property colons |
| `commaPadding` | boolean | true | Include space after commas |
| `commentPolicy` | CommentPolicy | TreatAsError | How to handle comments (TreatAsError, Remove, Preserve) |
| `preserveBlankLines` | boolean | false | Retain blank lines from input |
| `allowTrailingCommas` | boolean | false | Permit trailing commas in arrays/objects |
| `numberListAlignment` | NumberListAlignment | Decimal | Number alignment style (Left, Right, Decimal, Normalize) |

### Using the Builder

```java
FracturedJsonOptions options = FracturedJsonOptions.builder()
    .maxTotalLineLength(80)
    .indentSpaces(2)
    .commentPolicy(CommentPolicy.Preserve)
    .numberListAlignment(NumberListAlignment.Right)
    .preserveBlankLines(true)
    .allowTrailingCommas(true)
    .build();
```

## Package Structure

The library is organized into the following packages:

| Package | Description |
|---------|-------------|
| `io.github.fracturedjson.core` | Core formatting engine and configuration options |
| `io.github.fracturedjson.formatting` | Internal formatting utilities (buffers, templates) |
| `io.github.fracturedjson.parser` | Built-in JSON parser with comment support |
| `io.github.fracturedjson.parser.tokenizing` | Tokenizer for JSON parsing |
| `io.github.fracturedjson.jackson` | Jackson `JsonNode` integration (coming soon) |

## Requirements

- **Java**: 21 or higher
- **Optional**: Jackson Databind 2.18.2+ (for Jackson integration)

## Building from Source

```bash
# Clone the repository
git clone https://github.com/j-brooke/FracturedJson.git
cd FracturedJson-Java

# Build with Maven
mvn clean install

# Run tests
mvn test

# Generate Javadoc
mvn javadoc:javadoc
```

## Related Projects

- [FracturedJson](https://github.com/j-brooke/FracturedJson) - Original C# implementation
- [FracturedJson-Kotlin](https://github.com/fracturedjson/FracturedJson-Kotlin) - Kotlin port (source of this Java port)
- [FracturedJson-rs](https://github.com/fcoury/fracturedjson-rs) - Rust port
- [FracturedJsonJs](https://www.npmjs.com/package/fracturedjsonjs) - JavaScript/npm package
- [VS Code Extension](https://marketplace.visualstudio.com/items?itemName=j-brooke.fracturedjsonvsc) - Visual Studio Code extension

## License

MIT License - see [LICENSE](LICENSE) for details.

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## Acknowledgments

This Java port is based on the excellent [FracturedJson-Kotlin](https://github.com/fracturedjson/FracturedJson-Kotlin) implementation, which itself is a port of the original [FracturedJson](https://github.com/j-brooke/FracturedJson) C# library by J. Brooke.
