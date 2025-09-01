package com.jsontools.jsondiff;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Utility methods for JSON diff operations.
 */
public class JsonDiffUtils {

    /**
     * Returns elements in the first list that are not in the second list.
     */
    public static <T> List<T> arrayDifference(List<T> first, List<T> second) {
        Set<T> secondSet = new HashSet<>(second);
        return first.stream()
                .filter(item -> !secondSet.contains(item))
                .collect(Collectors.toList());
    }

    /**
     * Returns elements that are in both lists.
     */
    public static <T> List<T> arrayIntersection(List<T> first, List<T> second) {
        Set<T> secondSet = new HashSet<>(second);
        return first.stream()
                .filter(secondSet::contains)
                .collect(Collectors.toList());
    }

    /**
     * Creates a map from a list by using the provided key function.
     */
    public static <T> Map<String, T> keyBy(List<T> list, Function<T, Object> keyFunction) {
        return list.stream()
                .collect(Collectors.toMap(
                    item -> String.valueOf(keyFunction.apply(item)),
                    item -> item,
                    (existing, replacement) -> replacement
                ));
    }

    /**
     * Splits a JSONPath into segments, handling quotes and brackets properly.
     */
    public static List<String> splitJSONPath(String path) {
        List<String> parts = new ArrayList<>();
        StringBuilder currentPart = new StringBuilder();
        boolean inSingleQuotes = false;
        int inBrackets = 0;

        for (int i = 0; i < path.length(); i++) {
            char ch = path.charAt(i);

            if (ch == '\'' && (i == 0 || path.charAt(i - 1) != '\\')) {
                inSingleQuotes = !inSingleQuotes;
            } else if (ch == '[' && !inSingleQuotes) {
                inBrackets++;
            } else if (ch == ']' && !inSingleQuotes) {
                inBrackets--;
            }

            if (ch == '.' && !inSingleQuotes && inBrackets == 0) {
                parts.add(currentPart.toString());
                currentPart = new StringBuilder();
            } else {
                currentPart.append(ch);
            }
        }

        if (currentPart.length() > 0) {
            parts.add(currentPart.toString());
        }

        return parts;
    }

    /**
     * Determines the type of an object for diff comparison.
     */
    public static String getTypeOfObj(Object obj) {
        if (obj == Undefined.INSTANCE) {
            return "undefined";
        }
        if (obj == null) {
            return null;
        }
        
        if (obj instanceof Map) {
            return "Object";
        } else if (obj instanceof List) {
            return "Array";
        } else if (obj instanceof Date) {
            return "Date";
        } else if (obj instanceof String) {
            return "String";
        } else if (obj instanceof Number) {
            return "Number";
        } else if (obj instanceof Boolean) {
            return "Boolean";
        } else {
            return obj.getClass().getSimpleName();
        }
    }

    /**
     * Creates a JSONPath filter expression.
     */
    public static String filterExpression(String basePath, String filterKey, Object filterValue) {
        String value = filterValue instanceof Number ? filterValue.toString() : "'" + filterValue + "'";
        
        if (filterKey.contains(".")) {
            return basePath + "[?(@[" + filterKey + "]==" + value + ")]";
        } else {
            return basePath + "[?(@." + filterKey + "==" + value + ")]";
        }
    }

    /**
     * Appends a segment to a JSONPath.
     */
    public static String appendPath(String basePath, String nextSegment) {
        if (nextSegment.contains(".")) {
            return basePath + "[" + nextSegment + "]";
        } else {
            return basePath + "." + nextSegment;
        }
    }

    /**
     * Gets the key from a path array.
     */
    public static String getKey(List<String> path) {
        if (path == null || path.isEmpty()) {
            return "$root";
        }
        return path.get(path.size() - 1);
    }

    /**
     * Converts an array to an object/map using the specified unique key.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> convertArrayToObj(List<Object> arr, Object uniqKey) {
        Map<String, Object> result = new HashMap<>();
        
        if ("$value".equals(uniqKey)) {
            for (int i = 0; i < arr.size(); i++) {
                Object value = arr.get(i);
                result.put(String.valueOf(value), value);
            }
        } else if (!"$index".equals(uniqKey)) {
            // Handle string keys and function keys
            if (uniqKey instanceof String) {
                String keyStr = (String) uniqKey;
                for (int i = 0; i < arr.size(); i++) {
                    Object item = arr.get(i);
                    if (item instanceof Map) {
                        Map<String, Object> itemMap = (Map<String, Object>) item;
                        Object keyValue = itemMap.get(keyStr);
                        if (keyValue != null) {
                            result.put(String.valueOf(keyValue), item);
                        }
                    }
                }
            } else if (uniqKey instanceof Function) {
                Function<Object, Object> keyFunction = (Function<Object, Object>) uniqKey;
                for (int i = 0; i < arr.size(); i++) {
                    Object item = arr.get(i);
                    Object keyValue = keyFunction.apply(item);
                    if (keyValue != null) {
                        result.put(String.valueOf(keyValue), item);
                    }
                }
            }
        } else {
            // $index - use array indices
            for (int i = 0; i < arr.size(); i++) {
                result.put(String.valueOf(i), arr.get(i));
            }
        }
        
        return result;
    }
}