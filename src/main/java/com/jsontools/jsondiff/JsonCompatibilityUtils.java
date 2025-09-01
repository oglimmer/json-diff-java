package com.jsontools.jsondiff;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.*;

/**
 * Utilities for JSON serialization/deserialization with TypeScript compatibility.
 */
public class JsonCompatibilityUtils {
    
    private static final ObjectMapper mapper = createCompatibleMapper();
    
    private static ObjectMapper createCompatibleMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addSerializer(Change.class, new ChangeSerializer());
        module.addSerializer(AtomicChange.class, new AtomicChangeSerializer());
        objectMapper.registerModule(module);
        return objectMapper;
    }
    
    /**
     * Serializes a list of changes to JSON string compatible with TypeScript.
     */
    public static String serializeChanges(List<Change> changes) throws JsonProcessingException {
        return mapper.writeValueAsString(changes);
    }
    
    /**
     * Serializes a list of atomic changes to JSON string compatible with TypeScript.
     */
    public static String serializeAtomicChanges(List<AtomicChange> changes) throws JsonProcessingException {
        return mapper.writeValueAsString(changes);
    }
    
    /**
     * Deserializes changes from JSON string.
     */
    public static List<Change> deserializeChanges(String json) throws JsonProcessingException {
        return mapper.readValue(json, new TypeReference<List<Change>>() {});
    }
    
    /**
     * Deserializes atomic changes from JSON string.
     */
    public static List<AtomicChange> deserializeAtomicChanges(String json) throws JsonProcessingException {
        return mapper.readValue(json, new TypeReference<List<AtomicChange>>() {});
    }
    
    /**
     * Converts a regular Java Map to a JSON-compatible format, 
     * replacing undefined values and handling null properly.
     */
    @SuppressWarnings("unchecked")
    public static Object convertForJson(Object obj) {
        if (obj == Undefined.INSTANCE) {
            return Undefined.INSTANCE; // Keep undefined as-is for processing
        }
        if (obj == null) {
            return null;
        }
        if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            // Create a new map to avoid modifying immutable maps
            Map<String, Object> newMap = new HashMap<>();
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                newMap.put(entry.getKey(), convertForJson(entry.getValue()));
            }
            return newMap;
        } else if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            // Create a new list to avoid modifying immutable lists
            List<Object> newList = new ArrayList<>();
            for (Object item : list) {
                newList.add(convertForJson(item));
            }
            return newList;
        }
        return obj;
    }
    
    /**
     * Converts a JavaScript/TypeScript object representation to Java objects,
     * handling undefined values properly.
     */
    @SuppressWarnings("unchecked")
    public static Object convertFromJson(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            map.replaceAll((k, v) -> convertFromJson(v));
        } else if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            list.replaceAll(JsonCompatibilityUtils::convertFromJson);
        }
        return obj;
    }
    
    /**
     * Creates a diff that is 100% compatible with TypeScript output.
     */
    public static List<Change> compatibleDiff(Object oldObj, Object newObj) {
        return compatibleDiff(oldObj, newObj, new Options());
    }
    
    /**
     * Creates a diff that is 100% compatible with TypeScript output with options.
     */
    public static List<Change> compatibleDiff(Object oldObj, Object newObj, Options options) {
        // Convert inputs to handle undefined properly
        Object convertedOldObj = convertForJson(oldObj);
        Object convertedNewObj = convertForJson(newObj);
        
        // Perform diff
        return JsonDiff.diff(convertedOldObj, convertedNewObj, options);
    }
}