package com.jsontools.jsondiff;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Provides comparison functionality for JSON objects with enriched visualization.
 */
public class JsonCompare {

    /**
     * Creates a value node for comparison enrichment.
     */
    public static ComparisonEnrichedNode createValue(Object value) {
        return new ComparisonEnrichedNode(CompareOperation.UNCHANGED, value);
    }

    /**
     * Creates a container node for comparison enrichment.
     */
    public static ComparisonEnrichedNode createContainer(Object value) {
        return new ComparisonEnrichedNode(CompareOperation.CONTAINER, value);
    }

    /**
     * Creates an enriched representation of an object for comparison visualization.
     */
    @SuppressWarnings("unchecked")
    public static ComparisonEnrichedNode enrich(Object object) {
        String objectType = JsonDiffUtils.getTypeOfObj(object);

        switch (objectType != null ? objectType : "null") {
            case "Object":
                Map<String, Object> objMap = (Map<String, Object>) object;
                Map<String, ComparisonEnrichedNode> enrichedMap = new HashMap<>();
                
                for (Map.Entry<String, Object> entry : objMap.entrySet()) {
                    enrichedMap.put(entry.getKey(), enrich(entry.getValue()));
                }
                
                return createContainer(enrichedMap);

            case "Array":
                List<Object> objList = (List<Object>) object;
                List<ComparisonEnrichedNode> enrichedList = new ArrayList<>();
                
                for (Object item : objList) {
                    enrichedList.add(enrich(item));
                }
                
                return createContainer(enrichedList);

            case "null":
                return createValue(null);
            
            default:
                return createValue(object);
        }
    }

    /**
     * Applies a changelist to an enriched object for comparison visualization.
     */
    public static ComparisonEnrichedNode applyChangelist(ComparisonEnrichedNode object, List<AtomicChange> changelist) {
        for (AtomicChange entry : changelist) {
            // Transform the path for proper navigation
            String transformedPath = transformPath(entry.getPath());
            
            ComparisonEnrichedNode changeNode = new ComparisonEnrichedNode();
            changeNode.setType(entry.getType());
            changeNode.setValue(entry.getValue());
            changeNode.setOldValue(entry.getOldValue());
            
            switch (entry.getType()) {
                case ADD:
                case UPDATE:
                    setByPath(object, transformedPath, changeNode);
                    break;
                case REMOVE:
                    ComparisonEnrichedNode removeNode = new ComparisonEnrichedNode();
                    removeNode.setType(entry.getType());
                    removeNode.setValue(null);
                    removeNode.setOldValue(entry.getValue());
                    setByPath(object, transformedPath, removeNode);
                    break;
            }
        }
        return object;
    }

    /**
     * Compares two objects and returns an enriched comparison result.
     */
    public static ComparisonEnrichedNode compare(Object oldObject, Object newObject) {
        List<Change> changes = JsonDiff.diff(oldObject, newObject);
        List<AtomicChange> atomicChanges = JsonDiff.atomizeChangeset(changes);
        return applyChangelist(enrich(oldObject), atomicChanges);
    }

    // Private helper methods

    private static String transformPath(String path) {
        return path
            .replaceFirst("\\$\\.", "")
            .replaceAll("(\\[(?<array>\\d)\\]\\.)", "ARRVAL_START$1ARRVAL_END")
            .replaceAll("(?<dot>\\.)", ".value$1")
            .replaceFirst("\\.", "")
            .replaceAll("ARRVAL_START", ".value[")
            .replaceAll("ARRVAL_END", "].value.");
    }

    @SuppressWarnings("unchecked")
    private static void setByPath(ComparisonEnrichedNode obj, String path, ComparisonEnrichedNode value) {
        if (path.isEmpty()) {
            return;
        }
        
        List<String> parts = Arrays.asList(path.replaceAll("\\[(\\d+)\\]", ".$1").split("\\."));
        parts = parts.stream().filter(p -> !p.isEmpty()).collect(ArrayList::new, (list, item) -> list.add(item), ArrayList::addAll);
        
        Object current = obj;
        
        for (int i = 0; i < parts.size() - 1; i++) {
            String part = parts.get(i);
            
            if (current instanceof ComparisonEnrichedNode) {
                ComparisonEnrichedNode node = (ComparisonEnrichedNode) current;
                Object nodeValue = node.getValue();
                
                if (nodeValue instanceof Map) {
                    Map<String, Object> map = (Map<String, Object>) nodeValue;
                    if (!map.containsKey(part)) {
                        // Determine if next part is numeric (array index)
                        boolean nextIsNumeric = i + 1 < parts.size() && parts.get(i + 1).matches("\\d+");
                        if (nextIsNumeric) {
                            map.put(part, createContainer(new ArrayList<>()));
                        } else {
                            map.put(part, createContainer(new HashMap<>()));
                        }
                    }
                    current = map.get(part);
                } else if (nodeValue instanceof List) {
                    List<Object> list = (List<Object>) nodeValue;
                    try {
                        int index = Integer.parseInt(part);
                        while (list.size() <= index) {
                            list.add(createValue(null));
                        }
                        current = list.get(index);
                    } catch (NumberFormatException e) {
                        // Non-numeric part in list context, skip
                        System.out.println("Warning: Non-numeric index '" + part + "' in list context, skipping");
                        return;
                    }
                }
            }
        }
        
        String lastPart = parts.get(parts.size() - 1);
        if (current instanceof ComparisonEnrichedNode) {
            ComparisonEnrichedNode node = (ComparisonEnrichedNode) current;
            Object nodeValue = node.getValue();
            
            if (nodeValue instanceof Map) {
                ((Map<String, Object>) nodeValue).put(lastPart, value);
            } else if (nodeValue instanceof List) {
                List<Object> list = (List<Object>) nodeValue;
                try {
                    int index = Integer.parseInt(lastPart);
                    while (list.size() <= index) {
                        list.add(createValue(null));
                    }
                    list.set(index, value);
                } catch (NumberFormatException e) {
                    System.out.println("Warning: Cannot set non-numeric index '" + lastPart + "' in list, ignoring");
                }
            }
        }
    }
}