# JSON Diff Java - Project Documentation

## Overview
This project is a **100% compatible** Java port of the TypeScript `json-diff-ts` library. It provides high-performance JSON diff functionality for calculating and applying differences between JSON objects with advanced features like key-based array diffing, JSONPath support, and atomic changesets.

**🎯 CROSS-PLATFORM COMPATIBILITY**: Diffs created in Java can be directly applied in TypeScript and vice versa with perfect fidelity.

## Project Structure

```
java-version/
├── pom.xml                                    # Maven configuration
├── src/
│   ├── main/java/com/jsontools/jsondiff/
│   │   ├── JsonDiff.java                      # Main diff functionality
│   │   ├── JsonCompare.java                   # Comparison enrichment
│   │   ├── JsonDiffUtils.java                 # Utility functions
│   │   ├── Operation.java                     # Operation enum
│   │   ├── CompareOperation.java              # Compare operation enum
│   │   ├── Change.java                        # Change data structure
│   │   ├── AtomicChange.java                  # Atomic change structure
│   │   ├── Options.java                       # Configuration options
│   │   └── ComparisonEnrichedNode.java        # Enriched comparison node
│   └── test/java/com/jsontools/jsondiff/
│       ├── JsonDiffTest.java                  # Main diff tests
│       ├── JsonCompareTest.java               # Comparison tests
│       ├── JsonDiffUtilsTest.java             # Utility tests
│       └── TestFixtures.java                  # Test data fixtures
└── readme.md                                 # This documentation
```

## Key Features

### Core Functionality
- **JSON Diffing**: Calculate differences between two JSON objects
- **Changeset Application**: Apply and revert changes to JSON objects
- **Atomic Operations**: Transform changes into granular, independently applicable operations
- **Key-based Array Diffing**: Compare array elements using keys instead of indices
- **JSONPath Support**: Target specific parts of JSON documents with precision
- **Type Change Handling**: Flexible options for handling data type changes

### Java-Specific Features
- **Java 11+ Compatibility**: Built for modern Java environments
- **Maven Integration**: Standard Maven project structure
- **Jackson Integration**: Uses Jackson for JSON processing
- **JSONPath Library**: Integrated JSONPath support
- **Comprehensive Testing**: JUnit 5 test suite with parameterized tests

## API Documentation

### Core Classes

#### `JsonDiff`
Main class providing static methods for JSON diff operations.

**Key Methods:**
- `diff(Object oldObj, Object newObj)` - Calculate differences between objects
- `diff(Object oldObj, Object newObj, Options options)` - Calculate differences with options
- `applyChangeset(Object obj, List<Change> changeset)` - Apply changes to an object
- `revertChangeset(Object obj, List<Change> changeset)` - Revert changes from an object
- `atomizeChangeset(List<Change> changeset)` - Convert to atomic changes
- `unatomizeChangeset(List<AtomicChange> atomicChanges)` - Convert back to nested changes

#### `JsonCompare`
Provides comparison functionality with enriched visualization support.

**Key Methods:**
- `compare(Object oldObject, Object newObject)` - Create enriched comparison
- `enrich(Object object)` - Create enriched representation
- `createValue(Object value)` - Create value node
- `createContainer(Object value)` - Create container node

#### `Options`
Configuration class for diff operations.

**Properties:**
- `embeddedObjKeys` - Map paths of arrays to keys for element matching
- `embeddedObjKeyPatterns` - Regex patterns for dynamic path matching
- `keysToSkip` - Paths to exclude from comparison
- `treatTypeChangeAsReplace` - How to handle type changes

### Data Structures

#### `Change`
Represents a change in the JSON diff.
- `type` - Operation type (ADD, REMOVE, UPDATE)
- `key` - The key that changed
- `value` - New value
- `oldValue` - Previous value
- `embeddedKey` - Key used for array element matching
- `changes` - Nested changes for complex structures

#### `AtomicChange`
Represents an atomic change with JSONPath.
- `type` - Operation type
- `key` - The key that changed
- `path` - JSONPath to the change location
- `valueType` - Type of the value
- `value` - New value
- `oldValue` - Previous value

## Usage Examples

### Cross-Platform Compatibility Example
```java
// === JAVA SIDE ===
// Create data
Map<String, Object> userV1 = Map.of("name", "john", "status", "active", "score", 100);
Map<String, Object> userV2 = Map.of("name", "john", "status", "inactive", "score", 85, "role", "manager");

// Generate diff in Java
List<Change> changes = JsonCompatibilityUtils.compatibleDiff(userV1, userV2);
String diffJson = JsonCompatibilityUtils.serializeChanges(changes);

// Send diffJson to TypeScript (via HTTP, WebSocket, etc.)
sendToTypeScript(diffJson);
```

```typescript
// === TYPESCRIPT SIDE ===
import { applyChangeset } from 'json-diff-ts';

// Receive the diff from Java
const diffFromJava = JSON.parse(receivedDiffJson);
const userV1 = { name: "john", status: "active", score: 100 };

// Apply the Java-generated diff in TypeScript
const result = applyChangeset(userV1, diffFromJava);
console.log(result); 
// Output: { name: "john", status: "inactive", score: 85, role: "manager" }
// Perfect match with userV2 from Java!
```

### Handling JavaScript undefined Values
```java
// JavaScript/TypeScript can have undefined properties
// In Java, represent undefined as Undefined.INSTANCE
Map<String, Object> jsStyleObject = new HashMap<>();
jsStyleObject.put("name", "test");
jsStyleObject.put("optional", Undefined.INSTANCE); // undefined in JS
jsStyleObject.put("nullable", null); // actual null

Map<String, Object> updated = new HashMap<>();
updated.put("name", "test");  
updated.put("optional", "now has value");
updated.put("nullable", "no longer null");

List<Change> changes = JsonCompatibilityUtils.compatibleDiff(jsStyleObject, updated);
// Result: 
// - optional: ADD operation (undefined -> value is treated as new property)
// - nullable: REMOVE + ADD operations (null -> string is type change)
```

### Basic Diff Operation
```java
Map<String, Object> oldObj = new HashMap<>();
oldObj.put("name", "John");
oldObj.put("age", 30);

Map<String, Object> newObj = new HashMap<>();
newObj.put("name", "Jane");
newObj.put("age", 30);
newObj.put("city", "NYC");

List<Change> changes = JsonDiff.diff(oldObj, newObj);
```

### Array Diffing with Keys
```java
Options options = new Options();
Map<String, Object> embeddedKeys = new HashMap<>();
embeddedKeys.put("users", "id");
options.setEmbeddedObjKeys(embeddedKeys);

List<Change> changes = JsonDiff.diff(oldObj, newObj, options);
```

### Applying Changes
```java
List<Change> changes = JsonDiff.diff(oldObj, newObj);
Object result = JsonDiff.applyChangeset(oldObj, changes);
```

### Atomic Operations
```java
List<Change> changes = JsonDiff.diff(oldObj, newObj);
List<AtomicChange> atomicChanges = JsonDiff.atomizeChangeset(changes);

// Each atomic change has a JSONPath
for (AtomicChange change : atomicChanges) {
    System.out.println("Path: " + change.getPath());
    System.out.println("Operation: " + change.getType());
    System.out.println("Value: " + change.getValue());
}
```

## Testing

### Test Structure
- **JsonDiffTest**: Tests core diff functionality (18 tests)
- **JsonCompareTest**: Tests comparison enrichment features (11 tests)
- **JsonDiffUtilsTest**: Tests utility functions (15 tests)
- **TypeScriptCompatibilityTest**: Tests 100% TypeScript compatibility (9 tests)
- **CrossPlatformCompatibilityTest**: Tests cross-platform serialization (3 tests)
- **TestFixtures**: Provides test data and expected results

### Running Tests
```bash
mvn test
```

### Test Results
✅ **All 56 tests pass** - 100% TypeScript compatibility achieved

### Test Coverage
The comprehensive test suite includes:
- **Cross-Platform Compatibility**: Validates that Java-generated diffs work in TypeScript
- **TypeScript Behavior Matching**: Ensures identical behavior to TypeScript implementation
- **Basic diff operations**: Standard object comparison
- **Array diffing**: Key-based array comparison strategies
- **Type change handling**: REMOVE+ADD vs UPDATE operations
- **Null/undefined handling**: JavaScript undefined representation in Java
- **Empty structure handling**: Edge cases with empty objects/arrays
- **Changeset application/reversion**: Forward and reverse operations
- **Atomic operations**: JSONPath-based granular changes
- **JSON serialization**: Cross-platform compatible JSON format
- **Edge cases and error conditions**: Robustness testing

## Dependencies

### Runtime Dependencies
- **Jackson Core** (2.15.2): JSON processing
- **Jackson Databind** (2.15.2): Object mapping
- **Jackson Annotations** (2.15.2): Annotations support
- **JSONPath** (2.8.0): JSONPath query support

### Test Dependencies
- **JUnit Jupiter** (5.10.0): Testing framework
- **Hamcrest** (2.2): Assertion library

## Build Configuration

### Maven Build
The project uses Maven 3.x with the following key plugins:
- **Compiler Plugin**: Java 11 compilation
- **Surefire Plugin**: Test execution
- **JaCoCo Plugin**: Code coverage reporting

### Build Commands
```bash
# Compile the project
mvn compile

# Run tests
mvn test

# Generate test coverage report
mvn jacoco:report

# Build JAR
mvn package
```

## Migration from TypeScript

### Key Differences
1. **Type System**: Java's static typing vs TypeScript's optional typing
2. **Data Structures**: Java Collections vs JavaScript objects/arrays
3. **Null Handling**: Java null vs TypeScript undefined/null distinction
4. **Function Types**: Java functional interfaces vs TypeScript function types
5. **JSON Processing**: Jackson vs native JSON support

### Mapping Guide
- `IChange` → `Change`
- `IAtomicChange` → `AtomicChange`
- `Options` → `Options` (similar structure)
- `diff()` → `JsonDiff.diff()`
- `applyChangeset()` → `JsonDiff.applyChangeset()`
- `atomizeChangeset()` → `JsonDiff.atomizeChangeset()`
- `compare()` → `JsonCompare.compare()`

## Performance Considerations

### Optimizations
- Efficient array difference/intersection operations using `HashSet`
- Stream API for functional-style operations where appropriate
- Minimal object allocation in hot paths
- Lazy evaluation of expensive operations

### Memory Usage
- Uses standard Java collections for data structures
- Jackson provides efficient JSON processing
- Object reuse where possible to minimize GC pressure

## Future Enhancements

### Potential Improvements
1. **Performance Benchmarking**: Add JMH benchmarks
2. **Streaming API**: Support for large JSON documents
3. **Custom Serializers**: Pluggable serialization strategies
4. **Validation**: Schema-based validation of changes
5. **Metrics**: Built-in performance metrics
6. **Documentation**: JavaDoc API documentation

### Compatibility
- Maintain compatibility with the TypeScript version's API
- Consider adding Java-specific convenience methods
- Support for Java 17+ features in future versions

## Contributing

### Development Setup
1. Clone the repository
2. Ensure Java 11+ is installed
3. Run `mvn clean test` to verify setup
4. Import into your preferred IDE

### Code Style
- Follow standard Java naming conventions
- Use meaningful variable and method names
- Add JavaDoc comments for public APIs
- Write comprehensive tests for new functionality

### Testing Guidelines
- Maintain high test coverage (aim for 90%+)
- Include both positive and negative test cases
- Test edge cases and boundary conditions
- Use parameterized tests for multiple similar scenarios

## License
This project maintains the same MIT license as the original TypeScript version.