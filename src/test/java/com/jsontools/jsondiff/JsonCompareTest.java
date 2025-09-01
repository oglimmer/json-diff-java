package com.jsontools.jsondiff;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Unit tests for JsonCompare functionality.
 */
public class JsonCompareTest {

    @Test
    void testCreateValue() {
        ComparisonEnrichedNode node = JsonCompare.createValue("test");
        assertEquals(CompareOperation.UNCHANGED, node.getType());
        assertEquals("test", node.getValue());
    }

    @Test
    void testCreateContainer() {
        Map<String, Object> container = new HashMap<>();
        container.put("key", "value");
        
        ComparisonEnrichedNode node = JsonCompare.createContainer(container);
        assertEquals(CompareOperation.CONTAINER, node.getType());
        assertEquals(container, node.getValue());
    }

    @Test
    void testEnrichPrimitiveValue() {
        ComparisonEnrichedNode node = JsonCompare.enrich("test string");
        assertEquals(CompareOperation.UNCHANGED, node.getType());
        assertEquals("test string", node.getValue());
    }

    @Test
    void testEnrichObject() {
        Map<String, Object> obj = new HashMap<>();
        obj.put("name", "test");
        obj.put("age", 25);
        
        ComparisonEnrichedNode node = JsonCompare.enrich(obj);
        assertEquals(CompareOperation.CONTAINER, node.getType());
        
        @SuppressWarnings("unchecked")
        Map<String, ComparisonEnrichedNode> enrichedMap = (Map<String, ComparisonEnrichedNode>) node.getValue();
        
        assertTrue(enrichedMap.containsKey("name"));
        assertTrue(enrichedMap.containsKey("age"));
        
        assertEquals("test", enrichedMap.get("name").getValue());
        assertEquals(25, enrichedMap.get("age").getValue());
    }

    @Test
    void testEnrichArray() {
        List<Object> arr = Arrays.asList("item1", "item2", 123);
        
        ComparisonEnrichedNode node = JsonCompare.enrich(arr);
        assertEquals(CompareOperation.CONTAINER, node.getType());
        
        @SuppressWarnings("unchecked")
        List<ComparisonEnrichedNode> enrichedList = (List<ComparisonEnrichedNode>) node.getValue();
        
        assertEquals(3, enrichedList.size());
        assertEquals("item1", enrichedList.get(0).getValue());
        assertEquals("item2", enrichedList.get(1).getValue());
        assertEquals(123, enrichedList.get(2).getValue());
    }

    @Test
    void testEnrichNestedStructure() {
        Map<String, Object> nested = new HashMap<>();
        nested.put("inner", "value");
        
        Map<String, Object> obj = new HashMap<>();
        obj.put("nested", nested);
        obj.put("list", Arrays.asList(1, 2, 3));
        
        ComparisonEnrichedNode node = JsonCompare.enrich(obj);
        assertEquals(CompareOperation.CONTAINER, node.getType());
        
        @SuppressWarnings("unchecked")
        Map<String, ComparisonEnrichedNode> enrichedMap = (Map<String, ComparisonEnrichedNode>) node.getValue();
        
        ComparisonEnrichedNode nestedNode = enrichedMap.get("nested");
        assertEquals(CompareOperation.CONTAINER, nestedNode.getType());
        
        ComparisonEnrichedNode listNode = enrichedMap.get("list");
        assertEquals(CompareOperation.CONTAINER, listNode.getType());
    }

    @Test
    void testCompare() {
        Map<String, Object> oldObj = new HashMap<>();
        oldObj.put("name", "john");
        oldObj.put("age", 30);
        
        Map<String, Object> newObj = new HashMap<>();
        newObj.put("name", "jane");
        newObj.put("age", 30);
        newObj.put("city", "NYC");
        
        ComparisonEnrichedNode result = JsonCompare.compare(oldObj, newObj);
        assertNotNull(result);
        assertEquals(CompareOperation.CONTAINER, result.getType());
    }

    @Test
    void testApplyChangelist() {
        Map<String, Object> obj = new HashMap<>();
        obj.put("name", "original");
        
        ComparisonEnrichedNode enriched = JsonCompare.enrich(obj);
        
        List<AtomicChange> changes = Arrays.asList(
            new AtomicChange(Operation.UPDATE, "name", "$.name", "String", "updated", "original"),
            new AtomicChange(Operation.ADD, "age", "$.age", "Number", 25, null)
        );
        
        ComparisonEnrichedNode result = JsonCompare.applyChangelist(enriched, changes);
        assertNotNull(result);
        assertEquals(CompareOperation.CONTAINER, result.getType());
    }

    @Test
    void testEnrichNull() {
        ComparisonEnrichedNode node = JsonCompare.enrich(null);
        assertEquals(CompareOperation.UNCHANGED, node.getType());
        assertNull(node.getValue());
    }

    @Test
    void testEnrichEmptyStructures() {
        // Empty object
        ComparisonEnrichedNode emptyObj = JsonCompare.enrich(new HashMap<>());
        assertEquals(CompareOperation.CONTAINER, emptyObj.getType());
        assertTrue(((Map<?, ?>) emptyObj.getValue()).isEmpty());
        
        // Empty array
        ComparisonEnrichedNode emptyArr = JsonCompare.enrich(new ArrayList<>());
        assertEquals(CompareOperation.CONTAINER, emptyArr.getType());
        assertTrue(((List<?>) emptyArr.getValue()).isEmpty());
    }

    @Test
    void testCompareWithSimpleChanges() {
        // Create simple test objects to avoid path parsing issues
        Map<String, Object> oldObj = new HashMap<>();
        oldObj.put("name", "old");
        oldObj.put("value", 1);
        
        Map<String, Object> newObj = new HashMap<>();
        newObj.put("name", "new");
        newObj.put("value", 2);
        newObj.put("added", "test");
        
        ComparisonEnrichedNode result = JsonCompare.compare(oldObj, newObj);
        assertNotNull(result);
        assertEquals(CompareOperation.CONTAINER, result.getType());
        
        // The result should be an enriched version of oldObj with changes applied
        @SuppressWarnings("unchecked")
        Map<String, ComparisonEnrichedNode> enrichedMap = (Map<String, ComparisonEnrichedNode>) result.getValue();
        
        assertTrue(enrichedMap.containsKey("name"));
        assertTrue(enrichedMap.containsKey("value"));
    }
}