package com.jsontools.jsondiff;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Configuration options for JSON diff operations.
 */
public class Options {
    private Map<String, Object> embeddedObjKeys;
    private Map<Pattern, Object> embeddedObjKeyPatterns;
    private List<String> keysToSkip;
    private boolean treatTypeChangeAsReplace = true;

    public Options() {}

    public Options(Map<String, Object> embeddedObjKeys, List<String> keysToSkip, boolean treatTypeChangeAsReplace) {
        this.embeddedObjKeys = embeddedObjKeys;
        this.keysToSkip = keysToSkip;
        this.treatTypeChangeAsReplace = treatTypeChangeAsReplace;
    }

    /**
     * Map paths of arrays to a key or resolver function used to match elements when diffing.
     * Values can be String (key name) or Function<Object, Object> (resolver function).
     */
    public Map<String, Object> getEmbeddedObjKeys() {
        return embeddedObjKeys;
    }

    public void setEmbeddedObjKeys(Map<String, Object> embeddedObjKeys) {
        this.embeddedObjKeys = embeddedObjKeys;
    }

    /**
     * Map regex patterns to key or resolver function for matching array paths.
     */
    public Map<Pattern, Object> getEmbeddedObjKeyPatterns() {
        return embeddedObjKeyPatterns;
    }

    public void setEmbeddedObjKeyPatterns(Map<Pattern, Object> embeddedObjKeyPatterns) {
        this.embeddedObjKeyPatterns = embeddedObjKeyPatterns;
    }

    /**
     * Dotted paths to exclude from comparison, e.g. "meta.info".
     */
    public List<String> getKeysToSkip() {
        return keysToSkip;
    }

    public void setKeysToSkip(List<String> keysToSkip) {
        this.keysToSkip = keysToSkip;
    }

    /**
     * When true (default), a type change results in a REMOVE/ADD pair.
     * Set to false to treat it as an UPDATE.
     */
    public boolean isTreatTypeChangeAsReplace() {
        return treatTypeChangeAsReplace;
    }

    public void setTreatTypeChangeAsReplace(boolean treatTypeChangeAsReplace) {
        this.treatTypeChangeAsReplace = treatTypeChangeAsReplace;
    }

    /**
     * Gets the embedded object key for a given path, checking both string keys and regex patterns.
     */
    public Object getEmbeddedObjKey(String path) {
        if (embeddedObjKeys != null && embeddedObjKeys.containsKey(path)) {
            return embeddedObjKeys.get(path);
        }
        
        if (embeddedObjKeyPatterns != null) {
            for (Map.Entry<Pattern, Object> entry : embeddedObjKeyPatterns.entrySet()) {
                if (entry.getKey().matcher(path).matches()) {
                    return entry.getValue();
                }
            }
        }
        
        return null;
    }
}