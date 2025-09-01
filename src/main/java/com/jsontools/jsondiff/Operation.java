package com.jsontools.jsondiff;

/**
 * Enumeration representing the types of operations that can be performed on JSON objects.
 */
public enum Operation {
    /**
     * Remove an element from the object/array
     */
    REMOVE,
    
    /**
     * Add a new element to the object/array
     */
    ADD,
    
    /**
     * Update an existing element in the object/array
     */
    UPDATE
}