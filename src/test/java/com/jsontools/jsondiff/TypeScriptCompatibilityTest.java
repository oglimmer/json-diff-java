package com.jsontools.jsondiff;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests to ensure 100% compatibility with TypeScript json-diff-ts output.
 * These test cases are based on actual TypeScript output.
 */
public class TypeScriptCompatibilityTest {

    @Test
    @DisplayName("null to string should be REMOVE+ADD")
    void testNullToStringChange() {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("key", null);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("key", "value");
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2);
        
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
    @DisplayName("Type change with treatTypeChangeAsReplace=true should be REMOVE+ADD")
    void testTypeChangeAsReplace() {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("value", 1);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("value", "a");
        
        Options options = new Options();
        options.setTreatTypeChangeAsReplace(true);
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2, options);
        
        assertEquals(2, changes.size());
        
        Change remove = changes.get(0);
        assertEquals(Operation.REMOVE, remove.getType());
        assertEquals("value", remove.getKey());
        assertEquals(1, remove.getValue());
        
        Change add = changes.get(1);
        assertEquals(Operation.ADD, add.getType());
        assertEquals("value", add.getKey());
        assertEquals("a", add.getValue());
    }

    @Test
    @DisplayName("Type change with treatTypeChangeAsReplace=false should be UPDATE")
    void testTypeChangeAsUpdate() {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("value", 1);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("value", "a");
        
        Options options = new Options();
        options.setTreatTypeChangeAsReplace(false);
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2, options);
        
        assertEquals(1, changes.size());
        
        Change update = changes.get(0);
        assertEquals(Operation.UPDATE, update.getType());
        assertEquals("value", update.getKey());
        assertEquals("a", update.getValue());
        assertEquals(1, update.getOldValue());
    }

    @Test
    @DisplayName("undefined to null should be ADD only")
    void testUndefinedToNull() {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("key", Undefined.INSTANCE);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("key", null);
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2);
        
        assertEquals(1, changes.size());
        
        Change add = changes.get(0);
        assertEquals(Operation.ADD, add.getType());
        assertEquals("key", add.getKey());
        assertEquals(null, add.getValue());
    }

    @Test
    @DisplayName("Root level type change should use $root key")
    void testRootLevelTypeChange() {
        Options options = new Options();
        options.setTreatTypeChangeAsReplace(true);
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(1, "a", options);
        
        assertEquals(2, changes.size());
        
        Change remove = changes.get(0);
        assertEquals(Operation.REMOVE, remove.getType());
        assertEquals("$root", remove.getKey());
        assertEquals(1, remove.getValue());
        
        Change add = changes.get(1);
        assertEquals(Operation.ADD, add.getType());
        assertEquals("$root", add.getKey());
        assertEquals("a", add.getValue());
    }

    @Test
    @DisplayName("Complex diff with embedded keys should match TypeScript output")
    void testComplexDiffWithEmbeddedKeys() {
        // Create oldObj
        Map<String, Object> oldObj = new HashMap<>();
        oldObj.put("name", "joe");
        oldObj.put("age", 55);
        oldObj.put("mixed", 10);
        
        Map<String, Object> nested = new HashMap<>();
        nested.put("inner", 1);
        oldObj.put("nested", nested);
        
        oldObj.put("empty", Undefined.INSTANCE);
        
        List<Object> children = new ArrayList<>();
        Map<String, Object> kid1 = new HashMap<>();
        kid1.put("name", "kid1");
        kid1.put("age", 1);
        children.add(kid1);
        
        Map<String, Object> kid2 = new HashMap<>();
        kid2.put("name", "kid2");
        kid2.put("age", 2);
        children.add(kid2);
        
        oldObj.put("children", children);

        // Create newObj
        Map<String, Object> newObj = new HashMap<>();
        newObj.put("name", "smith");
        newObj.put("mixed", "10");
        
        Map<String, Object> newNested = new HashMap<>();
        newNested.put("inner", 2);
        newObj.put("nested", newNested);
        
        List<Object> newChildren = new ArrayList<>();
        Map<String, Object> newKid3 = new HashMap<>();
        newKid3.put("name", "kid3");
        newKid3.put("age", 3);
        newChildren.add(newKid3);
        
        Map<String, Object> newKid1 = new HashMap<>();
        newKid1.put("name", "kid1");
        newKid1.put("age", 0);
        newChildren.add(newKid1);
        
        Map<String, Object> newKid2 = new HashMap<>();
        newKid2.put("name", "kid2");
        newKid2.put("age", 2);
        newChildren.add(newKid2);
        
        newObj.put("children", newChildren);

        // Set up options
        Options options = new Options();
        Map<String, Object> embeddedKeys = new HashMap<>();
        embeddedKeys.put("children", "name");
        options.setEmbeddedObjKeys(embeddedKeys);

        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(oldObj, newObj, options);
        
        // Verify we have the expected changes
        assertTrue(changes.size() >= 5, "Should have at least 5 top-level changes");
        
        // Verify name change
        Optional<Change> nameChange = changes.stream()
                .filter(c -> "name".equals(c.getKey()) && c.getType() == Operation.UPDATE)
                .findFirst();
        assertTrue(nameChange.isPresent());
        assertEquals("smith", nameChange.get().getValue());
        assertEquals("joe", nameChange.get().getOldValue());
        
        // Verify mixed type change (should be REMOVE + ADD)
        long mixedRemoves = changes.stream()
                .filter(c -> "mixed".equals(c.getKey()) && c.getType() == Operation.REMOVE)
                .count();
        long mixedAdds = changes.stream()
                .filter(c -> "mixed".equals(c.getKey()) && c.getType() == Operation.ADD)
                .count();
        assertEquals(1, mixedRemoves);
        assertEquals(1, mixedAdds);
        
        // Verify children has embedded key
        Optional<Change> childrenChange = changes.stream()
                .filter(c -> "children".equals(c.getKey()))
                .findFirst();
        assertTrue(childrenChange.isPresent());
        assertEquals("name", childrenChange.get().getEmbeddedKey());
        
        // Verify age and empty removals
        boolean hasAgeRemove = changes.stream()
                .anyMatch(c -> "age".equals(c.getKey()) && c.getType() == Operation.REMOVE);
        boolean hasEmptyRemove = changes.stream()
                .anyMatch(c -> "empty".equals(c.getKey()) && c.getType() == Operation.REMOVE);
        
        assertTrue(hasAgeRemove, "Should have age removal");
        assertTrue(hasEmptyRemove, "Should have empty removal");
    }

    @Test
    @DisplayName("Atomic changes should have correct JSONPath format")
    void testAtomicChangesFormat() {
        Map<String, Object> oldObj = new HashMap<>();
        oldObj.put("name", "joe");
        
        Map<String, Object> newObj = new HashMap<>();
        newObj.put("name", "smith");
        newObj.put("age", 25);
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(oldObj, newObj);
        List<AtomicChange> atomicChanges = JsonDiff.atomizeChangeset(changes);
        
        assertEquals(2, atomicChanges.size());
        
        // Check name update
        AtomicChange nameChange = atomicChanges.stream()
                .filter(c -> "name".equals(c.getKey()))
                .findFirst()
                .orElseThrow();
        
        assertEquals(Operation.UPDATE, nameChange.getType());
        assertEquals("$.name", nameChange.getPath());
        assertEquals("String", nameChange.getValueType());
        assertEquals("smith", nameChange.getValue());
        assertEquals("joe", nameChange.getOldValue());
        
        // Check age addition
        AtomicChange ageChange = atomicChanges.stream()
                .filter(c -> "age".equals(c.getKey()))
                .findFirst()
                .orElseThrow();
        
        assertEquals(Operation.ADD, ageChange.getType());
        assertEquals("$.age", ageChange.getPath());
        assertEquals("Number", ageChange.getValueType());
        assertEquals(25, ageChange.getValue());
    }

    @Test
    @DisplayName("JSON serialization should match TypeScript format")
    void testJsonSerialization() throws Exception {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("key", null);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("key", "value");
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2);
        String json = JsonCompatibilityUtils.serializeChanges(changes);
        
        // Should match TypeScript format exactly
        assertTrue(json.contains("\"type\":\"REMOVE\""));
        assertTrue(json.contains("\"key\":\"key\""));
        assertTrue(json.contains("\"value\":null"));
        assertTrue(json.contains("\"type\":\"ADD\""));
        assertTrue(json.contains("\"value\":\"value\""));
        
        // Verify we can deserialize back
        List<Change> deserialized = JsonCompatibilityUtils.deserializeChanges(json);
        assertEquals(changes.size(), deserialized.size());
    }

    @Test
    @DisplayName("undefined values should not appear in JSON value field")
    void testUndefinedSerialization() throws Exception {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("key", "value");
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("key", Undefined.INSTANCE);
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2);
        
        assertEquals(1, changes.size());
        Change change = changes.get(0);
        assertEquals(Operation.REMOVE, change.getType());
        assertEquals("key", change.getKey());
        assertEquals("value", change.getValue()); // Raw value should be actual value, not undefined
        
        // When serialized, undefined should not appear as a value field
        String json = JsonCompatibilityUtils.serializeChanges(changes);
        assertTrue(json.contains("\"value\":\"value\""));
        assertFalse(json.contains("undefined"));
    }
}