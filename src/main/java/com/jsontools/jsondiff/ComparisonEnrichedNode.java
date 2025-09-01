package com.jsontools.jsondiff;

import java.util.Objects;

/**
 * Represents an enriched node in the comparison tree.
 */
public class ComparisonEnrichedNode {
    private Object type; // Can be Operation or CompareOperation
    private Object value; // Can be ComparisonEnrichedNode, List<ComparisonEnrichedNode>, or any primitive
    private Object oldValue;

    public ComparisonEnrichedNode() {}

    public ComparisonEnrichedNode(Object type, Object value) {
        this.type = type;
        this.value = value;
    }

    public ComparisonEnrichedNode(Object type, Object value, Object oldValue) {
        this.type = type;
        this.value = value;
        this.oldValue = oldValue;
    }

    public Object getType() {
        return type;
    }

    public void setType(Object type) {
        this.type = type;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    public Object getOldValue() {
        return oldValue;
    }

    public void setOldValue(Object oldValue) {
        this.oldValue = oldValue;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        ComparisonEnrichedNode that = (ComparisonEnrichedNode) obj;
        return Objects.equals(type, that.type) &&
               Objects.equals(value, that.value) &&
               Objects.equals(oldValue, that.oldValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, value, oldValue);
    }

    @Override
    public String toString() {
        return "ComparisonEnrichedNode{" +
                "type=" + type +
                ", value=" + value +
                ", oldValue=" + oldValue +
                '}';
    }
}