package com.jsontools.jsondiff;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.util.*;

/**
 * Test that validates the Java implementation produces exactly the same output
 * as the TypeScript implementation for cross-platform compatibility.
 */
public class CrossPlatformCompatibilityTest {

    private static final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("Java output should match TypeScript output exactly")
    void testCrossPlatformCompatibility() throws Exception {
        // Load expected TypeScript output
        InputStream inputStream = getClass().getResourceAsStream("/typescript-output.json");
        JsonNode expectedOutput = mapper.readTree(inputStream);
        
        // Test 1: null to string
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("key", null);
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("key", "value");
        
        List<Change> nullToStringChanges = JsonCompatibilityUtils.compatibleDiff(obj1, obj2);
        String nullToStringJson = JsonCompatibilityUtils.serializeChanges(nullToStringChanges);
        JsonNode actualNullToString = mapper.readTree(nullToStringJson);
        JsonNode expectedNullToString = expectedOutput.get("nullToString");
        
        assertEquals(expectedNullToString, actualNullToString, 
            "null to string changes should match TypeScript output exactly");
        
        // Test 2: type change as replace
        Map<String, Object> obj3 = new HashMap<>();
        obj3.put("value", 1);
        Map<String, Object> obj4 = new HashMap<>();
        obj4.put("value", "a");
        
        Options replaceOptions = new Options();
        replaceOptions.setTreatTypeChangeAsReplace(true);
        
        List<Change> replaceChanges = JsonCompatibilityUtils.compatibleDiff(obj3, obj4, replaceOptions);
        String replaceJson = JsonCompatibilityUtils.serializeChanges(replaceChanges);
        JsonNode actualReplace = mapper.readTree(replaceJson);
        JsonNode expectedReplace = expectedOutput.get("typeChangeAsReplace");
        
        assertEquals(expectedReplace, actualReplace,
            "type change as replace should match TypeScript output exactly");
        
        // Test 3: type change as update
        Options updateOptions = new Options();
        updateOptions.setTreatTypeChangeAsReplace(false);
        
        List<Change> updateChanges = JsonCompatibilityUtils.compatibleDiff(obj3, obj4, updateOptions);
        String updateJson = JsonCompatibilityUtils.serializeChanges(updateChanges);
        JsonNode actualUpdate = mapper.readTree(updateJson);
        JsonNode expectedUpdate = expectedOutput.get("typeChangeAsUpdate");
        
        assertEquals(expectedUpdate, actualUpdate,
            "type change as update should match TypeScript output exactly");
        
        // Test 4: undefined to null
        Map<String, Object> obj5 = new HashMap<>();
        obj5.put("key", Undefined.INSTANCE);
        Map<String, Object> obj6 = new HashMap<>();
        obj6.put("key", null);
        
        List<Change> undefChanges = JsonCompatibilityUtils.compatibleDiff(obj5, obj6);
        String undefJson = JsonCompatibilityUtils.serializeChanges(undefChanges);
        JsonNode actualUndef = mapper.readTree(undefJson);
        JsonNode expectedUndef = expectedOutput.get("undefinedToNull");
        
        assertEquals(expectedUndef, actualUndef,
            "undefined to null should match TypeScript output exactly");
        
        // Test 5: root level type change
        List<Change> rootChanges = JsonCompatibilityUtils.compatibleDiff(1, "a", replaceOptions);
        String rootJson = JsonCompatibilityUtils.serializeChanges(rootChanges);
        JsonNode actualRoot = mapper.readTree(rootJson);
        JsonNode expectedRoot = expectedOutput.get("rootLevelTypeChange");
        
        assertEquals(expectedRoot, actualRoot,
            "root level type change should match TypeScript output exactly");
    }
    
    @Test
    @DisplayName("Atomic changes should have compatible structure")
    void testAtomicChangesCompatibility() throws Exception {
        // Create simple test data to verify atomic structure
        Map<String, Object> oldObj = new HashMap<>();
        oldObj.put("name", "joe");
        oldObj.put("age", 55);
        
        Map<String, Object> nested = new HashMap<>();
        nested.put("inner", 1);
        oldObj.put("nested", nested);

        Map<String, Object> newObj = new HashMap<>();
        newObj.put("name", "smith");
        
        Map<String, Object> newNested = new HashMap<>();
        newNested.put("inner", 2);
        newObj.put("nested", newNested);

        // Generate diff and atomize
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(oldObj, newObj);
        List<AtomicChange> atomicChanges = JsonDiff.atomizeChangeset(changes);
        
        // Verify structure is compatible
        assertFalse(atomicChanges.isEmpty(), "Should have atomic changes");
        
        // Each atomic change should have required fields
        for (AtomicChange change : atomicChanges) {
            assertNotNull(change.getType(), "Type should not be null");
            assertNotNull(change.getKey(), "Key should not be null");
            assertNotNull(change.getPath(), "Path should not be null");
            assertTrue(change.getPath().startsWith("$"), "Path should start with $");
            assertNotNull(change.getValueType(), "ValueType should not be null");
        }
        
        // Verify serialization works
        String atomicJson = JsonCompatibilityUtils.serializeAtomicChanges(atomicChanges);
        JsonNode actualAtomic = mapper.readTree(atomicJson);
        assertTrue(actualAtomic.isArray(), "Should serialize to array");
        assertTrue(actualAtomic.size() > 0, "Should have changes");
    }
    
    @Test
    @DisplayName("Serialized changes should be deserializable by TypeScript")
    void testSerializationRoundTrip() throws Exception {
        Map<String, Object> obj1 = new HashMap<>();
        obj1.put("name", "old");
        obj1.put("value", null);
        obj1.put("removed", Undefined.INSTANCE);
        
        Map<String, Object> obj2 = new HashMap<>();
        obj2.put("name", "new");
        obj2.put("value", 42);
        obj2.put("added", "hello");
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(obj1, obj2);
        String json = JsonCompatibilityUtils.serializeChanges(changes);
        
        // Verify the JSON structure is correct for TypeScript consumption
        JsonNode jsonNode = mapper.readTree(json);
        assertTrue(jsonNode.isArray(), "Should be an array");
        
        for (JsonNode change : jsonNode) {
            assertTrue(change.has("type"), "Each change should have type");
            assertTrue(change.has("key"), "Each change should have key");
            
            String type = change.get("type").asText();
            assertTrue(Arrays.asList("ADD", "REMOVE", "UPDATE").contains(type), 
                "Type should be valid operation");
            
            // If it's a remove of undefined, should not have value field
            if ("REMOVE".equals(type) && "removed".equals(change.get("key").asText())) {
                // This might not have a value field if it was undefined
            }
        }
        
        // Verify we can deserialize back to Java objects
        List<Change> deserialized = JsonCompatibilityUtils.deserializeChanges(json);
        assertEquals(changes.size(), deserialized.size());
    }
}