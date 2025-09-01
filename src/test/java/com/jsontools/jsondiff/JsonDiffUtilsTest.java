package com.jsontools.jsondiff;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.function.Function;

/**
 * Unit tests for JsonDiffUtils.
 */
public class JsonDiffUtilsTest {

    @Test
    void testArrayDifference() {
        List<String> first = Arrays.asList("a", "b", "c", "d");
        List<String> second = Arrays.asList("b", "d", "e");
        
        List<String> diff = JsonDiffUtils.arrayDifference(first, second);
        assertEquals(Arrays.asList("a", "c"), diff);
    }

    @Test
    void testArrayIntersection() {
        List<String> first = Arrays.asList("a", "b", "c", "d");
        List<String> second = Arrays.asList("b", "d", "e");
        
        List<String> intersection = JsonDiffUtils.arrayIntersection(first, second);
        assertEquals(Arrays.asList("b", "d"), intersection);
    }

    @Test
    void testKeyBy() {
        List<Map<String, Object>> items = new ArrayList<>();
        
        Map<String, Object> item1 = new HashMap<>();
        item1.put("id", "1");
        item1.put("name", "Alice");
        items.add(item1);
        
        Map<String, Object> item2 = new HashMap<>();
        item2.put("id", "2");
        item2.put("name", "Bob");
        items.add(item2);
        
        Function<Map<String, Object>, Object> keyFunc = item -> item.get("id");
        Map<String, Map<String, Object>> keyed = JsonDiffUtils.keyBy(items, keyFunc);
        
        assertEquals(2, keyed.size());
        assertTrue(keyed.containsKey("1"));
        assertTrue(keyed.containsKey("2"));
        assertEquals("Alice", keyed.get("1").get("name"));
        assertEquals("Bob", keyed.get("2").get("name"));
    }

    @Test
    void testSplitJSONPath() {
        List<String> parts = JsonDiffUtils.splitJSONPath("$.root.nested.array[0].field");
        List<String> expected = Arrays.asList("$", "root", "nested", "array[0]", "field");
        assertEquals(expected, parts);
    }

    @Test
    void testSplitJSONPathWithQuotes() {
        List<String> parts = JsonDiffUtils.splitJSONPath("$.root['complex.key'].field");
        List<String> expected = Arrays.asList("$", "root['complex.key']", "field");
        assertEquals(expected, parts);
    }

    @Test
    void testGetTypeOfObj() {
        assertEquals("Object", JsonDiffUtils.getTypeOfObj(new HashMap<>()));
        assertEquals("Array", JsonDiffUtils.getTypeOfObj(new ArrayList<>()));
        assertEquals("String", JsonDiffUtils.getTypeOfObj("test"));
        assertEquals("Number", JsonDiffUtils.getTypeOfObj(123));
        assertEquals("Number", JsonDiffUtils.getTypeOfObj(123.45));
        assertEquals("Boolean", JsonDiffUtils.getTypeOfObj(true));
        assertEquals("Date", JsonDiffUtils.getTypeOfObj(new Date()));
        assertNull(JsonDiffUtils.getTypeOfObj(null));
    }

    @Test
    void testFilterExpression() {
        String expr = JsonDiffUtils.filterExpression("$.items", "id", "123");
        assertEquals("$.items[?(@.id=='123')]", expr);
        
        String exprWithNumber = JsonDiffUtils.filterExpression("$.items", "index", 5);
        assertEquals("$.items[?(@.index==5)]", exprWithNumber);
        
        String exprWithDottedKey = JsonDiffUtils.filterExpression("$.items", "nested.key", "value");
        assertEquals("$.items[?(@[nested.key]=='value')]", exprWithDottedKey);
    }

    @Test
    void testAppendPath() {
        String path = JsonDiffUtils.appendPath("$", "root");
        assertEquals("$.root", path);
        
        String pathWithDots = JsonDiffUtils.appendPath("$.root", "field.with.dots");
        assertEquals("$.root[field.with.dots]", pathWithDots);
    }

    @Test
    void testGetKey() {
        List<String> path = Arrays.asList("root", "nested", "field");
        assertEquals("field", JsonDiffUtils.getKey(path));
        
        List<String> emptyPath = new ArrayList<>();
        assertEquals("$root", JsonDiffUtils.getKey(emptyPath));
        
        assertEquals("$root", JsonDiffUtils.getKey(null));
    }

    @Test
    void testConvertArrayToObjWithIndex() {
        List<Object> arr = Arrays.asList("a", "b", "c");
        Map<String, Object> result = JsonDiffUtils.convertArrayToObj(arr, "$index");
        
        assertEquals(3, result.size());
        assertEquals("a", result.get("0"));
        assertEquals("b", result.get("1"));
        assertEquals("c", result.get("2"));
    }

    @Test
    void testConvertArrayToObjWithValue() {
        List<Object> arr = Arrays.asList("apple", "banana", "cherry");
        Map<String, Object> result = JsonDiffUtils.convertArrayToObj(arr, "$value");
        
        assertEquals(3, result.size());
        assertEquals("apple", result.get("apple"));
        assertEquals("banana", result.get("banana"));
        assertEquals("cherry", result.get("cherry"));
    }

    @Test
    void testConvertArrayToObjWithStringKey() {
        List<Object> arr = new ArrayList<>();
        
        Map<String, Object> item1 = new HashMap<>();
        item1.put("id", "1");
        item1.put("name", "Alice");
        arr.add(item1);
        
        Map<String, Object> item2 = new HashMap<>();
        item2.put("id", "2");
        item2.put("name", "Bob");
        arr.add(item2);
        
        Map<String, Object> result = JsonDiffUtils.convertArrayToObj(arr, "id");
        
        assertEquals(2, result.size());
        assertTrue(result.containsKey("1"));
        assertTrue(result.containsKey("2"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> alice = (Map<String, Object>) result.get("1");
        assertEquals("Alice", alice.get("name"));
    }

    @Test
    void testConvertArrayToObjWithFunction() {
        List<Object> arr = new ArrayList<>();
        
        Map<String, Object> item1 = new HashMap<>();
        item1.put("id", "1");
        item1.put("name", "Alice");
        arr.add(item1);
        
        Map<String, Object> item2 = new HashMap<>();
        item2.put("id", "2");
        item2.put("name", "Bob");
        arr.add(item2);
        
        Function<Object, Object> keyFunc = obj -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) obj;
            return map.get("id");
        };
        
        Map<String, Object> result = JsonDiffUtils.convertArrayToObj(arr, keyFunc);
        
        assertEquals(2, result.size());
        assertTrue(result.containsKey("1"));
        assertTrue(result.containsKey("2"));
    }

    @Test
    void testEmptyCollections() {
        List<String> empty1 = new ArrayList<>();
        List<String> empty2 = new ArrayList<>();
        
        assertTrue(JsonDiffUtils.arrayDifference(empty1, empty2).isEmpty());
        assertTrue(JsonDiffUtils.arrayIntersection(empty1, empty2).isEmpty());
        
        List<String> nonEmpty = Arrays.asList("a", "b");
        assertEquals(nonEmpty, JsonDiffUtils.arrayDifference(nonEmpty, empty1));
        assertTrue(JsonDiffUtils.arrayIntersection(nonEmpty, empty1).isEmpty());
    }

    @Test
    void testConvertArrayToObjEdgeCases() {
        // Empty array
        List<Object> emptyArr = new ArrayList<>();
        Map<String, Object> result = JsonDiffUtils.convertArrayToObj(emptyArr, "$index");
        assertTrue(result.isEmpty());
        
        // Array with null values
        List<Object> arrWithNulls = Arrays.asList("a", null, "c");
        Map<String, Object> resultWithNulls = JsonDiffUtils.convertArrayToObj(arrWithNulls, "$index");
        assertEquals(3, resultWithNulls.size());
        assertEquals("a", resultWithNulls.get("0"));
        assertNull(resultWithNulls.get("1"));
        assertEquals("c", resultWithNulls.get("2"));
    }
}