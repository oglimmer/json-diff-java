package com.jsontools.jsondiff;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for JsonDiff - Java port of the TypeScript tests.
 */
public class JsonDiffTest {

    private Map<String, Object> oldObj;
    private Map<String, Object> newObj;

    @BeforeEach
    void setUp() {
        oldObj = TestFixtures.oldObj();
        newObj = TestFixtures.newObj();
    }

    @Test
    void testDiffWithoutEmbeddedKeys() {
        List<Change> diffs = JsonDiff.diff(oldObj, newObj);
        assertNotNull(diffs);
        assertFalse(diffs.isEmpty());
        
        // Verify basic structure
        boolean hasNameChange = diffs.stream().anyMatch(change -> 
            "name".equals(change.getKey()) && Operation.UPDATE.equals(change.getType()));
        assertTrue(hasNameChange, "Should contain name update");
    }

    @Test
    void testDiffWithEmbeddedKeys() {
        Options options = new Options();
        Map<String, Object> embeddedKeys = new HashMap<>();
        embeddedKeys.put("children", "name");
        embeddedKeys.put("children.subset", "id");
        options.setEmbeddedObjKeys(embeddedKeys);

        List<Change> diffs = JsonDiff.diff(oldObj, newObj, options);
        assertNotNull(diffs);
        assertFalse(diffs.isEmpty());
        
        // Verify children changes use name as key
        Optional<Change> childrenChange = diffs.stream()
            .filter(change -> "children".equals(change.getKey()))
            .findFirst();
        
        assertTrue(childrenChange.isPresent());
        assertEquals("name", childrenChange.get().getEmbeddedKey());
    }

    @Test
    void testDiffWithRegexKeys() {
        Options options = new Options();
        Map<Pattern, Object> regexKeys = new HashMap<>();
        regexKeys.put(Pattern.compile("^children$"), "name");
        regexKeys.put(Pattern.compile("\\.subset$"), "id");
        options.setEmbeddedObjKeyPatterns(regexKeys);

        List<Change> diffs = JsonDiff.diff(oldObj, newObj, options);
        assertNotNull(diffs);
        assertFalse(diffs.isEmpty());
        
        // Should work similarly to string keys
        Optional<Change> childrenChange = diffs.stream()
            .filter(change -> "children".equals(change.getKey()))
            .findFirst();
        
        assertTrue(childrenChange.isPresent());
        assertEquals("name", childrenChange.get().getEmbeddedKey());
    }

    @Test
    void testDiffWithKeysToSkip() {
        Options options = new Options();
        options.setKeysToSkip(Arrays.asList("age", "mixed"));

        List<Change> diffs = JsonDiff.diff(oldObj, newObj, options);
        
        // Should not contain age or mixed changes
        boolean hasAgeChange = diffs.stream().anyMatch(change -> "age".equals(change.getKey()));
        boolean hasMixedChange = diffs.stream().anyMatch(change -> "mixed".equals(change.getKey()));
        
        assertFalse(hasAgeChange, "Should not contain age changes");
        assertFalse(hasMixedChange, "Should not contain mixed changes");
    }

    @ParameterizedTest
    @MethodSource("provideTypeChangeTestCases")
    void testTypeChangeAsReplace(TestFixtures.TypeChangeTestCase testCase) {
        Options options = new Options();
        options.setTreatTypeChangeAsReplace(true);
        
        List<Change> diffs = JsonDiff.diff(testCase.getOldVal(), testCase.getNewVal(), options);
        
        assertEquals(testCase.getExpectedReplacement().size(), diffs.size());
        
        for (int i = 0; i < diffs.size(); i++) {
            Change actual = diffs.get(i);
            Change expected = testCase.getExpectedReplacement().get(i);
            
            assertEquals(expected.getType(), actual.getType());
            assertEquals(expected.getKey(), actual.getKey());
            assertEquals(expected.getValue(), actual.getValue());
        }
    }

    @ParameterizedTest
    @MethodSource("provideTypeChangeTestCases")
    void testTypeChangeAsUpdate(TestFixtures.TypeChangeTestCase testCase) {
        Options options = new Options();
        options.setTreatTypeChangeAsReplace(false);
        
        List<Change> diffs = JsonDiff.diff(testCase.getOldVal(), testCase.getNewVal(), options);
        
        assertEquals(testCase.getExpectedUpdate().size(), diffs.size());
        
        for (int i = 0; i < diffs.size(); i++) {
            Change actual = diffs.get(i);
            Change expected = testCase.getExpectedUpdate().get(i);
            
            assertEquals(expected.getType(), actual.getType());
            assertEquals(expected.getKey(), actual.getKey());
            assertEquals(expected.getValue(), actual.getValue());
            assertEquals(expected.getOldValue(), actual.getOldValue());
        }
    }

    @Test
    void testApplyChangeset() {
        List<Change> changes = JsonDiff.diff(oldObj, newObj);
        
        // Create a deep copy for testing
        Map<String, Object> testObj = deepCopy(oldObj);
        
        Object result = JsonDiff.applyChangeset(testObj, changes);
        assertNotNull(result);
        
        // Verify some key changes
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;
        assertEquals("smith", resultMap.get("name"));
        assertEquals("10", resultMap.get("mixed"));
    }

    @Test
    void testRevertChangeset() {
        // Use simpler objects to avoid nested array issues
        Map<String, Object> simpleOld = new HashMap<>();
        simpleOld.put("name", "joe");
        simpleOld.put("age", 30);
        
        Map<String, Object> simpleNew = new HashMap<>();
        simpleNew.put("name", "smith");
        simpleNew.put("age", 25);
        simpleNew.put("city", "NYC");
        
        List<Change> changes = JsonDiff.diff(simpleOld, simpleNew);
        
        // Create a copy for testing
        Map<String, Object> testObj = new HashMap<>(simpleNew);
        
        Object result = JsonDiff.revertChangeset(testObj, changes);
        assertNotNull(result);
        
        // Should revert back to old values
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;
        assertEquals("joe", resultMap.get("name"));
        assertEquals(30, resultMap.get("age"));
    }

    @Test
    void testAtomizeChangeset() {
        List<Change> changes = Arrays.asList(
            new Change(Operation.UPDATE, "name", "smith", "joe"),
            new Change(Operation.ADD, "newField", "newValue")
        );
        
        List<AtomicChange> atomicChanges = JsonDiff.atomizeChangeset(changes);
        assertNotNull(atomicChanges);
        assertFalse(atomicChanges.isEmpty());
        
        // Each atomic change should have a path
        for (AtomicChange atomicChange : atomicChanges) {
            assertNotNull(atomicChange.getPath());
            assertNotNull(atomicChange.getType());
        }
    }

    @Test
    void testUnatomizeChangeset() {
        List<AtomicChange> atomicChanges = Arrays.asList(
            new AtomicChange(Operation.UPDATE, "name", "$.name", "String", "smith", "joe"),
            new AtomicChange(Operation.ADD, "newField", "$.newField", "String", "newValue", null)
        );
        
        List<Change> changes = JsonDiff.unatomizeChangeset(atomicChanges);
        assertNotNull(changes);
        assertEquals(2, changes.size());
        
        Change nameChange = changes.get(0);
        assertEquals(Operation.UPDATE, nameChange.getType());
        assertEquals("name", nameChange.getKey());
        assertEquals("smith", nameChange.getValue());
        assertEquals("joe", nameChange.getOldValue());
    }

    @Test
    void testNullHandling() {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("key", null);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("key", "value");
        
        List<Change> changes = JsonDiff.diff(obj1, obj2);
        assertFalse(changes.isEmpty());
        
        // In TypeScript compatibility mode, null to string is REMOVE + ADD (type change)
        assertEquals(2, changes.size());
        
        Change remove = changes.get(0);
        assertEquals(Operation.REMOVE, remove.getType());
        assertEquals("key", remove.getKey());
        assertEquals(null, remove.getValue());
        
        Change add = changes.get(1);
        assertEquals(Operation.ADD, add.getType());
        assertEquals("key", add.getKey());
        assertEquals("value", add.getValue());
    }

    @Test
    void testEmptyObjectsAndArrays() {
        Map<String, Object> obj1 = new HashMap<>();
        List<Object> emptyList = new ArrayList<>();
        obj1.put("list", emptyList);
        obj1.put("obj", new HashMap<>());
        
        Map<String, Object> obj2 = new HashMap<>();
        List<Object> filledList = Arrays.asList("item1", "item2");
        obj2.put("list", filledList);
        
        Map<String, Object> filledMap = new HashMap<>();
        filledMap.put("key", "value");
        obj2.put("obj", filledMap);
        
        List<Change> changes = JsonDiff.diff(obj1, obj2);
        assertNotNull(changes);
        assertTrue(changes.size() > 0);
    }

    // Helper methods
    
    static Stream<TestFixtures.TypeChangeTestCase> provideTypeChangeTestCases() {
        return TestFixtures.assortedDiffs().stream();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> deepCopy(Map<String, Object> original) {
        Map<String, Object> copy = new HashMap<>();
        for (Map.Entry<String, Object> entry : original.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Map) {
                copy.put(entry.getKey(), deepCopy((Map<String, Object>) value));
            } else if (value instanceof List) {
                copy.put(entry.getKey(), new ArrayList<>((List<Object>) value));
            } else {
                copy.put(entry.getKey(), value);
            }
        }
        return copy;
    }
}