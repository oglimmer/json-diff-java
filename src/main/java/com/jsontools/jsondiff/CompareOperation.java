package com.jsontools.jsondiff;

/**
 * Enumeration representing the types of operations used in comparison enrichment.
 */
public enum CompareOperation {
    /**
     * Represents a container object/array in the comparison tree
     */
    CONTAINER,
    
    /**
     * Represents an unchanged value in the comparison tree
     */
    UNCHANGED
}