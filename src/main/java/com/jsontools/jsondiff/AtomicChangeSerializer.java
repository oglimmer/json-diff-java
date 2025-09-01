package com.jsontools.jsondiff;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;

/**
 * Custom serializer for AtomicChange objects to handle undefined values properly.
 */
public class AtomicChangeSerializer extends JsonSerializer<AtomicChange> {

    @Override
    public void serialize(AtomicChange change, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeStartObject();
        
        // Always include type, key, path
        gen.writeStringField("type", change.getType().name());
        gen.writeStringField("key", change.getKey());
        gen.writeStringField("path", change.getPath());
        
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
        
        // Always include valueType
        if (change.getValueType() != null) {
            gen.writeStringField("valueType", change.getValueType());
        }
        
        gen.writeEndObject();
    }
}