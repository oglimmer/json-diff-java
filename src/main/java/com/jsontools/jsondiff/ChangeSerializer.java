package com.jsontools.jsondiff;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;

/**
 * Custom serializer for Change objects to handle undefined values properly.
 */
public class ChangeSerializer extends JsonSerializer<Change> {

    @Override
    public void serialize(Change change, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeStartObject();
        
        // Always include type and key
        gen.writeStringField("type", change.getType().name());
        gen.writeStringField("key", change.getKey());
        
        // Include embeddedKey if present
        if (change.getEmbeddedKey() != null) {
            gen.writeStringField("embeddedKey", change.getEmbeddedKey());
        }
        
        // Handle value - only include if not undefined
        Object rawValue = change.getRawValue();
        if (rawValue != Undefined.INSTANCE) {
            if (rawValue == null) {
                gen.writeNullField("value");
            } else {
                gen.writeObjectField("value", rawValue);
            }
        }
        
        // Handle oldValue
        if (change.getOldValue() != null) {
            if (change.getOldValue() == Undefined.INSTANCE) {
                // Don't include oldValue field for undefined
            } else {
                gen.writeObjectField("oldValue", change.getOldValue());
            }
        }
        
        // Include changes if present
        if (change.getChanges() != null && !change.getChanges().isEmpty()) {
            gen.writeObjectField("changes", change.getChanges());
        }
        
        gen.writeEndObject();
    }
}