package com.jsontools.jsondiff;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Represents JavaScript undefined value for TypeScript compatibility.
 * This is a singleton that serializes to nothing when the value is undefined.
 */
public final class Undefined {
    public static final Undefined INSTANCE = new Undefined();
    
    private Undefined() {}
    
    @JsonValue
    public String toJson() {
        return null; // This will exclude the field from JSON when serialized
    }
    
    @Override
    public String toString() {
        return "undefined";
    }
    
    @Override
    public boolean equals(Object obj) {
        return obj instanceof Undefined;
    }
    
    @Override
    public int hashCode() {
        return "undefined".hashCode();
    }
}