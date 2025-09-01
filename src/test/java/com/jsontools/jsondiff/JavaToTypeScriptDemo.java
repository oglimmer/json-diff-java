package com.jsontools.jsondiff;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.*;

/**
 * Demo showing how to create diffs in Java that can be applied in TypeScript.
 */
public class JavaToTypeScriptDemo {

    @Test
    @DisplayName("Generate a diff in Java that TypeScript can consume")
    void demonstrateJavaToTypeScriptCompatibility() throws Exception {
        System.out.println("=== JAVA TO TYPESCRIPT COMPATIBILITY DEMO ===\n");
        
        // Create sample data
        Map<String, Object> oldVersion = new HashMap<>();
        oldVersion.put("user", "john_doe");
        oldVersion.put("status", "active");
        oldVersion.put("score", 100);
        oldVersion.put("metadata", null);
        
        List<Object> tags = Arrays.asList("developer", "senior");
        oldVersion.put("tags", tags);
        
        Map<String, Object> newVersion = new HashMap<>();
        newVersion.put("user", "john_doe");
        newVersion.put("status", "inactive"); 
        newVersion.put("score", 85);
        newVersion.put("metadata", Map.of("lastLogin", "2023-12-01"));
        newVersion.put("tags", Arrays.asList("developer", "senior", "team-lead"));
        newVersion.put("role", "manager");
        
        // Generate diff using Java
        System.out.println("1. GENERATING DIFF IN JAVA:");
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(oldVersion, newVersion);
        
        for (Change change : changes) {
            System.out.println("  - " + change.getType() + " " + change.getKey() + 
                (change.getValue() != null ? " = " + change.getValue() : ""));
        }
        
        // Serialize to JSON (this can be sent to TypeScript)
        String diffJson = JsonCompatibilityUtils.serializeChanges(changes);
        System.out.println("\n2. SERIALIZED DIFF (for TypeScript consumption):");
        System.out.println(diffJson);
        
        // Show atomic changes for precise targeting
        System.out.println("\n3. ATOMIC CHANGES (with JSONPath):");
        List<AtomicChange> atomicChanges = JsonDiff.atomizeChangeset(changes);
        String atomicJson = JsonCompatibilityUtils.serializeAtomicChanges(atomicChanges);
        
        for (AtomicChange atomicChange : atomicChanges) {
            System.out.println("  - " + atomicChange.getType() + " at " + atomicChange.getPath() + 
                " (" + atomicChange.getValueType() + ")");
        }
        
        System.out.println("\n4. ATOMIC CHANGES JSON (for TypeScript consumption):");
        System.out.println(atomicJson);
        
        // Apply changes in Java to verify
        System.out.println("\n5. APPLYING CHANGES IN JAVA:");
        Object result = JsonDiff.applyChangeset(new HashMap<>(oldVersion), changes);
        System.out.println("Result equals new version: " + result.equals(newVersion));
        
        System.out.println("\n=== INSTRUCTIONS FOR TYPESCRIPT CONSUMPTION ===");
        System.out.println("To use this diff in TypeScript:");
        System.out.println("1. Send the JSON diff over HTTP/WebSocket/etc.");
        System.out.println("2. In TypeScript: import { applyChangeset } from 'json-diff-ts';");
        System.out.println("3. Apply: const result = applyChangeset(oldObject, diffFromJava);");
        System.out.println("4. The result will be identical to newVersion!");
        
        System.out.println("\nFor atomic changes:");
        System.out.println("1. Send the atomic changes JSON");
        System.out.println("2. In TypeScript: import { unatomizeChangeset, applyChangeset } from 'json-diff-ts';");
        System.out.println("3. Convert: const changeset = unatomizeChangeset(atomicChangesFromJava);");
        System.out.println("4. Apply: const result = applyChangeset(oldObject, changeset);");
    }

    @Test 
    @DisplayName("Show handling of undefined values for JS compatibility")
    void demonstrateUndefinedHandling() throws Exception {
        System.out.println("=== UNDEFINED VALUES DEMO ===\n");
        
        // In JavaScript/TypeScript, properties can be undefined
        // In Java, we represent this with Undefined.INSTANCE
        Map<String, Object> jsObject = new HashMap<>();
        jsObject.put("name", "test");
        jsObject.put("optional", Undefined.INSTANCE); // This represents JS undefined
        jsObject.put("nullable", null); // This is actual null
        
        Map<String, Object> updatedObject = new HashMap<>();
        updatedObject.put("name", "test");
        updatedObject.put("optional", "now has value");
        updatedObject.put("nullable", "no longer null");
        
        List<Change> changes = JsonCompatibilityUtils.compatibleDiff(jsObject, updatedObject);
        String json = JsonCompatibilityUtils.serializeChanges(changes);
        
        System.out.println("Changes handling undefined properly:");
        System.out.println(json);
        
        System.out.println("\nNote: When 'optional' changes from undefined to a value,");
        System.out.println("it's an ADD operation (not UPDATE) because undefined means");
        System.out.println("the property didn't exist in JavaScript/TypeScript.");
    }
}