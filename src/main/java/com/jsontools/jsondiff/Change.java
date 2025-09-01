package com.jsontools.jsondiff;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import java.util.List;
import java.util.Objects;

/**
 * Represents a change in the JSON diff, including the operation type, key, value, and any nested changes.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonSerialize(using = ChangeSerializer.class)
public class Change {
    private Operation type;
    private String key;
    private String embeddedKey;
    private Object value;
    private Object oldValue;
    private List<Change> changes;

    public Change() {}

    public Change(Operation type, String key, Object value) {
        this.type = type;
        this.key = key;
        this.value = value;
    }

    public Change(Operation type, String key, Object value, Object oldValue) {
        this.type = type;
        this.key = key;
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

    public String getEmbeddedKey() {
        return embeddedKey;
    }

    public void setEmbeddedKey(String embeddedKey) {
        this.embeddedKey = embeddedKey;
    }

    @JsonInclude(JsonInclude.Include.CUSTOM)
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

    public List<Change> getChanges() {
        return changes;
    }

    public void setChanges(List<Change> changes) {
        this.changes = changes;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Change change = (Change) obj;
        return type == change.type &&
               Objects.equals(key, change.key) &&
               Objects.equals(embeddedKey, change.embeddedKey) &&
               Objects.equals(value, change.value) &&
               Objects.equals(oldValue, change.oldValue) &&
               Objects.equals(changes, change.changes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, key, embeddedKey, value, oldValue, changes);
    }

    @Override
    public String toString() {
        return "Change{" +
                "type=" + type +
                ", key='" + key + '\'' +
                ", embeddedKey='" + embeddedKey + '\'' +
                ", value=" + value +
                ", oldValue=" + oldValue +
                ", changes=" + changes +
                '}';
    }
}