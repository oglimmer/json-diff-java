package com.jsontools.jsondiff;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import java.util.Objects;

/**
 * Represents an atomic change with a JSONPath, making it independently applicable.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonSerialize(using = AtomicChangeSerializer.class)
public class AtomicChange {
    private Operation type;
    private String key;
    private String path;
    private String valueType;
    private Object value;
    private Object oldValue;

    public AtomicChange() {}

    public AtomicChange(Operation type, String key, String path, String valueType, Object value, Object oldValue) {
        this.type = type;
        this.key = key;
        this.path = path;
        this.valueType = valueType;
        this.value = value;
        this.oldValue = oldValue;
    }

    public Operation getType() {
        return type;
    }

    public void setType(Operation type) {
        this.type = type;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getValueType() {
        return valueType;
    }

    public void setValueType(String valueType) {
        this.valueType = valueType;
    }

    public Object getValue() {
        return value == Undefined.INSTANCE ? null : value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    /**
     * Gets the raw value including Undefined instances
     */
    public Object getRawValue() {
        return value;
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
        AtomicChange that = (AtomicChange) obj;
        return type == that.type &&
               Objects.equals(key, that.key) &&
               Objects.equals(path, that.path) &&
               Objects.equals(valueType, that.valueType) &&
               Objects.equals(value, that.value) &&
               Objects.equals(oldValue, that.oldValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, key, path, valueType, value, oldValue);
    }

    @Override
    public String toString() {
        return "AtomicChange{" +
                "type=" + type +
                ", key='" + key + '\'' +
                ", path='" + path + '\'' +
                ", valueType='" + valueType + '\'' +
                ", value=" + value +
                ", oldValue=" + oldValue +
                '}';
    }
}