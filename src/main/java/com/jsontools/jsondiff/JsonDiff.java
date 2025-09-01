package com.jsontools.jsondiff;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Main class for performing JSON diff operations.
 * Port of the TypeScript json-diff-ts library.
 */
public class JsonDiff {

    /**
     * Computes the difference between two objects.
     *
     * @param oldObj The original object
     * @param newObj The updated object
     * @return List of changes that transform the old object into the new object
     */
    public static List<Change> diff(Object oldObj, Object newObj) {
        return diff(oldObj, newObj, new Options());
    }

    /**
     * Computes the difference between two objects with options.
     *
     * @param oldObj The original object
     * @param newObj The updated object
     * @param options Configuration options for the diff operation
     * @return List of changes that transform the old object into the new object
     */
    public static List<Change> diff(Object oldObj, Object newObj, Options options) {
        // Trim leading '.' from keys in embeddedObjKeys
        Options processedOptions = preprocessOptions(options);
        
        return compare(oldObj, newObj, new ArrayList<>(), new ArrayList<>(), processedOptions);
    }

    /**
     * Applies all changes in the changeset to the object.
     *
     * @param obj The object to apply changes to
     * @param changeset The changeset to apply
     * @return The object after changes have been applied
     */
    @SuppressWarnings("unchecked")
    public static Object applyChangeset(Object obj, List<Change> changeset) {
        if (changeset == null) {
            return obj;
        }

        for (Change change : changeset) {
            Operation type = change.getType();
            Object value = change.getValue();
            String embeddedKey = change.getEmbeddedKey();

            if (value != null || type == Operation.REMOVE || (value == null && type == Operation.ADD)) {
                applyLeafChange(obj, change, embeddedKey);
            } else {
                if (obj instanceof Map) {
                    Map<String, Object> objMap = (Map<String, Object>) obj;
                    applyBranchChange(objMap.get(change.getKey()), change);
                }
            }
        }
        return obj;
    }

    /**
     * Reverts the changes made to an object based on a given changeset.
     *
     * @param obj The object on which to revert changes
     * @param changeset The changeset to revert
     * @return The object after changes have been reverted
     */
    public static Object revertChangeset(Object obj, List<Change> changeset) {
        if (changeset == null) {
            return obj;
        }

        List<Change> reversedChangeset = new ArrayList<>(changeset);
        Collections.reverse(reversedChangeset);

        for (Change change : reversedChangeset) {
            Object value = change.getValue();
            Operation type = change.getType();
            
            if (change.getChanges() == null || (value == null && type == Operation.REMOVE)) {
                revertLeafChange(obj, change);
            } else {
                revertBranchChange(obj, change);
            }
        }

        return obj;
    }

    /**
     * Atomizes a changeset into an array of single changes.
     */
    public static List<AtomicChange> atomizeChangeset(List<Change> changeset) {
        return atomizeChangeset(changeset, "$", null);
    }

    /**
     * Atomizes a changeset into an array of single changes with path and embedded key.
     */
    public static List<AtomicChange> atomizeChangeset(Object obj, String path, String embeddedKey) {
        List<AtomicChange> result = new ArrayList<>();
        
        if (obj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Change> changeList = (List<Change>) obj;
            for (Change change : changeList) {
                result.addAll(atomizeChangeset(change, path, embeddedKey));
            }
        } else if (obj instanceof Change) {
            Change change = (Change) obj;
            
            if (change.getChanges() != null || embeddedKey != null) {
                if (embeddedKey != null) {
                    String[] pathAndChange = handleEmbeddedKey(embeddedKey, change, path);
                    path = pathAndChange[0];
                    if (pathAndChange.length > 1) {
                        // Return atomic change directly
                        AtomicChange atomicChange = new AtomicChange();
                        atomicChange.setType(change.getType());
                        atomicChange.setKey(change.getKey());
                        atomicChange.setPath(path);
                        atomicChange.setValueType(JsonDiffUtils.getTypeOfObj(change.getValue()));
                        atomicChange.setValue(change.getValue());
                        atomicChange.setOldValue(change.getOldValue());
                        result.add(atomicChange);
                        return result;
                    }
                } else {
                    path = JsonDiffUtils.appendPath(path, change.getKey());
                }
                result.addAll(atomizeChangeset(change.getChanges() != null ? change.getChanges() : change, path, change.getEmbeddedKey()));
            } else {
                String valueType = JsonDiffUtils.getTypeOfObj(change.getValue());
                String finalPath = path;
                
                if (!finalPath.endsWith("[" + change.getKey() + "]")) {
                    if (!"Object".equals(valueType)) {
                        // Check for duplicate filter values at the end
                        boolean endsWithFilterValue = false;
                        int filterEndIdx = path.lastIndexOf(")]");
                        if (filterEndIdx != -1) {
                            int filterStartIdx = path.lastIndexOf("==", filterEndIdx);
                            if (filterStartIdx != -1) {
                                String filterValue = path.substring(filterStartIdx + 2, filterEndIdx)
                                    .replaceAll("^'|'$", "");
                                endsWithFilterValue = filterValue.equals(change.getKey());
                            }
                        }
                        if (!endsWithFilterValue) {
                            finalPath = JsonDiffUtils.appendPath(path, change.getKey());
                        }
                    } else {
                        finalPath = JsonDiffUtils.appendPath(path, change.getKey());
                    }
                }
                
                AtomicChange atomicChange = new AtomicChange();
                atomicChange.setType(change.getType());
                atomicChange.setKey(change.getKey());
                atomicChange.setPath(finalPath);
                atomicChange.setValueType(valueType);
                atomicChange.setValue(change.getValue());
                atomicChange.setOldValue(change.getOldValue());
                result.add(atomicChange);
            }
        }
        
        return result;
    }

    /**
     * Transforms an atomized changeset into a nested changeset.
     */
    public static List<Change> unatomizeChangeset(List<AtomicChange> atomicChanges) {
        List<Change> result = new ArrayList<>();

        for (AtomicChange atomicChange : atomicChanges) {
            Change change = new Change();
            Change ptr = change;

            List<String> segments = JsonDiffUtils.splitJSONPath(atomicChange.getPath());

            if (segments.size() == 1) {
                ptr.setKey(atomicChange.getKey());
                ptr.setType(atomicChange.getType());
                ptr.setValue(atomicChange.getValue());
                ptr.setOldValue(atomicChange.getOldValue());
                result.add(ptr);
            } else {
                for (int i = 1; i < segments.size(); i++) {
                    String segment = segments.get(i);
                    Pattern arrayPattern = Pattern.compile("^([^\\[\\]]+)\\[\\?\\(@\\.?([^=]*)=='([^']+)'\\)\\]$|^(.+)\\[(\\d+)\\]$");
                    Matcher matcher = arrayPattern.matcher(segment);

                    if (matcher.find()) {
                        String key;
                        String embeddedKey;
                        String arrKey;
                        
                        if (matcher.group(1) != null) {
                            key = matcher.group(1);
                            embeddedKey = matcher.group(2).isEmpty() ? "$value" : matcher.group(2);
                            arrKey = matcher.group(3);
                        } else {
                            key = matcher.group(4);
                            embeddedKey = "$index";
                            arrKey = matcher.group(5);
                        }

                        if (i == segments.size() - 1) {
                            // Leaf
                            ptr.setKey(key);
                            ptr.setEmbeddedKey(embeddedKey);
                            ptr.setType(Operation.UPDATE);
                            Change leafChange = new Change();
                            leafChange.setType(atomicChange.getType());
                            leafChange.setKey(arrKey);
                            leafChange.setValue(atomicChange.getValue());
                            leafChange.setOldValue(atomicChange.getOldValue());
                            ptr.setChanges(Arrays.asList(leafChange));
                        } else {
                            // Branch
                            ptr.setKey(key);
                            ptr.setEmbeddedKey(embeddedKey);
                            ptr.setType(Operation.UPDATE);
                            Change newPtr = new Change();
                            Change branchChange = new Change();
                            branchChange.setType(Operation.UPDATE);
                            branchChange.setKey(arrKey);
                            branchChange.setChanges(Arrays.asList(newPtr));
                            ptr.setChanges(Arrays.asList(branchChange));
                            ptr = newPtr;
                        }
                    } else {
                        if (i == segments.size() - 1) {
                            // Leaf
                            ptr.setKey(segment);
                            ptr.setType(atomicChange.getType());
                            ptr.setValue(atomicChange.getValue());
                            ptr.setOldValue(atomicChange.getOldValue());
                        } else {
                            // Branch
                            ptr.setKey(segment);
                            ptr.setType(Operation.UPDATE);
                            Change newPtr = new Change();
                            ptr.setChanges(Arrays.asList(newPtr));
                            ptr = newPtr;
                        }
                    }
                }
                result.add(change);
            }
        }
        return result;
    }

    // Private helper methods

    private static Options preprocessOptions(Options options) {
        if (options == null) {
            return new Options();
        }
        
        Options processed = new Options();
        processed.setKeysToSkip(options.getKeysToSkip());
        processed.setTreatTypeChangeAsReplace(options.isTreatTypeChangeAsReplace());
        processed.setEmbeddedObjKeyPatterns(options.getEmbeddedObjKeyPatterns());
        
        // Trim leading '.' from embedded object keys
        if (options.getEmbeddedObjKeys() != null) {
            Map<String, Object> trimmedKeys = new HashMap<>();
            for (Map.Entry<String, Object> entry : options.getEmbeddedObjKeys().entrySet()) {
                String key = entry.getKey();
                if (key.startsWith(".")) {
                    key = key.substring(1);
                }
                trimmedKeys.put(key, entry.getValue());
            }
            processed.setEmbeddedObjKeys(trimmedKeys);
        }
        
        return processed;
    }

    @SuppressWarnings("unchecked")
    private static List<Change> compare(Object oldObj, Object newObj, List<String> path, List<String> keyPath, Options options) {
        List<Change> changes = new ArrayList<>();

        // Check if the current path should be skipped
        String currentPath = String.join(".", keyPath);
        if (shouldSkipPath(currentPath, options.getKeysToSkip())) {
            return changes;
        }

        String typeOfOldObj = JsonDiffUtils.getTypeOfObj(oldObj);
        String typeOfNewObj = JsonDiffUtils.getTypeOfObj(newObj);

        // treatTypeChangeAsReplace logic - matches TypeScript exactly  
        if (options.isTreatTypeChangeAsReplace() && !Objects.equals(typeOfOldObj, typeOfNewObj)) {
            // Only add a REMOVE operation if oldObj is not undefined
            if (!"undefined".equals(typeOfOldObj)) {
                changes.add(new Change(Operation.REMOVE, JsonDiffUtils.getKey(path), oldObj));
            }

            // As undefined is not serialized into JSON, it should not count as an added value.
            if (!"undefined".equals(typeOfNewObj)) {
                changes.add(new Change(Operation.ADD, JsonDiffUtils.getKey(path), newObj));
            }

            return changes;
        }

        if ("undefined".equals(typeOfNewObj) && !"undefined".equals(typeOfOldObj)) {
            changes.add(new Change(Operation.REMOVE, JsonDiffUtils.getKey(path), oldObj));
            return changes;
        }

        if ("Object".equals(typeOfNewObj) && "Array".equals(typeOfOldObj)) {
            changes.add(new Change(Operation.UPDATE, JsonDiffUtils.getKey(path), newObj, oldObj));
            return changes;
        }

        if (typeOfNewObj == null) {
            if (typeOfOldObj != null) {
                changes.add(new Change(Operation.UPDATE, JsonDiffUtils.getKey(path), newObj, oldObj));
            }
            return changes;
        }

        switch (typeOfOldObj != null ? typeOfOldObj : "null") {
            case "Date":
                if ("Date".equals(typeOfNewObj)) {
                    Date oldDate = (Date) oldObj;
                    Date newDate = (Date) newObj;
                    changes.addAll(comparePrimitives(oldDate.getTime(), newDate.getTime(), path)
                        .stream()
                        .map(c -> new Change(c.getType(), c.getKey(), new Date(((Number) c.getValue()).longValue()), new Date(((Number) c.getOldValue()).longValue())))
                        .collect(Collectors.toList()));
                } else {
                    changes.addAll(comparePrimitives(oldObj, newObj, path));
                }
                break;
            case "Object":
                List<Change> diffs = compareObject((Map<String, Object>) oldObj, (Map<String, Object>) newObj, path, keyPath, false, options);
                if (!diffs.isEmpty()) {
                    if (!path.isEmpty()) {
                        Change updateChange = new Change();
                        updateChange.setType(Operation.UPDATE);
                        updateChange.setKey(JsonDiffUtils.getKey(path));
                        updateChange.setChanges(diffs);
                        changes.add(updateChange);
                    } else {
                        changes.addAll(diffs);
                    }
                }
                break;
            case "Array":
                changes.addAll(compareArray((List<Object>) oldObj, (List<Object>) newObj, path, keyPath, options));
                break;
            case "undefined":
                // undefined case is handled above
                break;
            default:
                // This includes null and all primitives
                changes.addAll(comparePrimitives(oldObj, newObj, path));
        }

        return changes;
    }

    @SuppressWarnings("unchecked")
    private static List<Change> compareObject(Map<String, Object> oldObj, Map<String, Object> newObj, 
                                            List<String> path, List<String> keyPath, boolean skipPath, Options options) {
        List<Change> changes = new ArrayList<>();

        Set<String> oldKeys = oldObj.keySet();
        Set<String> newKeys = newObj.keySet();

        Set<String> intersectionKeys = new HashSet<>(oldKeys);
        intersectionKeys.retainAll(newKeys);

        for (String key : intersectionKeys) {
            List<String> newPath = new ArrayList<>(path);
            newPath.add(key);
            List<String> newKeyPath = skipPath ? keyPath : new ArrayList<>(keyPath);
            if (!skipPath) {
                newKeyPath.add(key);
            }

            List<Change> diffs = compare(oldObj.get(key), newObj.get(key), newPath, newKeyPath, options);
            changes.addAll(diffs);
        }

        Set<String> addedKeys = new HashSet<>(newKeys);
        addedKeys.removeAll(oldKeys);
        for (String key : addedKeys) {
            List<String> newPath = new ArrayList<>(path);
            newPath.add(key);
            List<String> newKeyPath = skipPath ? keyPath : new ArrayList<>(keyPath);
            if (!skipPath) {
                newKeyPath.add(key);
            }

            String currentPath = String.join(".", newKeyPath);
            if (!shouldSkipPath(currentPath, options.getKeysToSkip())) {
                changes.add(new Change(Operation.ADD, JsonDiffUtils.getKey(newPath), newObj.get(key)));
            }
        }

        Set<String> deletedKeys = new HashSet<>(oldKeys);
        deletedKeys.removeAll(newKeys);
        for (String key : deletedKeys) {
            List<String> newPath = new ArrayList<>(path);
            newPath.add(key);
            List<String> newKeyPath = skipPath ? keyPath : new ArrayList<>(keyPath);
            if (!skipPath) {
                newKeyPath.add(key);
            }

            String currentPath = String.join(".", newKeyPath);
            if (!shouldSkipPath(currentPath, options.getKeysToSkip())) {
                changes.add(new Change(Operation.REMOVE, JsonDiffUtils.getKey(newPath), oldObj.get(key)));
            }
        }

        return changes;
    }

    @SuppressWarnings("unchecked")
    private static List<Change> compareArray(List<Object> oldObj, List<Object> newObj, 
                                           List<String> path, List<String> keyPath, Options options) {
        if (!"Array".equals(JsonDiffUtils.getTypeOfObj(newObj))) {
            return Arrays.asList(new Change(Operation.UPDATE, JsonDiffUtils.getKey(path), newObj, oldObj));
        }

        Object objectKey = getObjectKey(options, keyPath);
        Object uniqKey = objectKey != null ? objectKey : "$index";

        Map<String, Object> indexedOldObj = JsonDiffUtils.convertArrayToObj(oldObj, uniqKey);
        Map<String, Object> indexedNewObj = JsonDiffUtils.convertArrayToObj(newObj, uniqKey);

        List<Change> diffs = compareObject(indexedOldObj, indexedNewObj, path, keyPath, true, options);
        if (!diffs.isEmpty()) {
            Change arrayChange = new Change();
            arrayChange.setType(Operation.UPDATE);
            arrayChange.setKey(JsonDiffUtils.getKey(path));
            
            if (uniqKey instanceof Function && ((Function<?, ?>) uniqKey).toString().contains("arity:2")) {
                // Handle function with shouldReturnKeyName parameter
                arrayChange.setEmbeddedKey("id"); // Default assumption
            } else {
                arrayChange.setEmbeddedKey(String.valueOf(uniqKey));
            }
            arrayChange.setChanges(diffs);
            return Arrays.asList(arrayChange);
        } else {
            return new ArrayList<>();
        }
    }

    private static Object getObjectKey(Options options, List<String> keyPath) {
        if (options == null) {
            return null;
        }

        String path = String.join(".", keyPath);
        return options.getEmbeddedObjKey(path);
    }

    private static boolean shouldSkipPath(String currentPath, List<String> keysToSkip) {
        if (keysToSkip == null || keysToSkip.isEmpty()) {
            return false;
        }

        for (String skipPath : keysToSkip) {
            if (currentPath.equals(skipPath)) {
                return true;
            }
            
            if (skipPath.contains(".") && skipPath.startsWith(currentPath + ".")) {
                return false; // Don't skip, we need to process the parent
            }
            
            if (skipPath.contains(".")) {
                String[] skipParts = skipPath.split("\\.");
                String[] currentParts = currentPath.split("\\.");
                
                if (currentParts.length >= skipParts.length) {
                    boolean allMatch = true;
                    for (int i = 0; i < skipParts.length; i++) {
                        if (!skipParts[i].equals(currentParts[i])) {
                            allMatch = false;
                            break;
                        }
                    }
                    if (allMatch) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }

    private static List<Change> comparePrimitives(Object oldObj, Object newObj, List<String> path) {
        List<Change> changes = new ArrayList<>();
        if (!Objects.equals(oldObj, newObj)) {
            changes.add(new Change(Operation.UPDATE, JsonDiffUtils.getKey(path), newObj, oldObj));
        }
        return changes;
    }

    @SuppressWarnings("unchecked")
    private static void applyLeafChange(Object obj, Change change, String embeddedKey) {
        Operation type = change.getType();
        String key = change.getKey();
        Object value = change.getValue();

        switch (type) {
            case ADD:
                addKeyValue(obj, key, value, embeddedKey);
                break;
            case UPDATE:
                modifyKeyValue(obj, key, value);
                break;
            case REMOVE:
                removeKey(obj, key, embeddedKey);
                break;
        }
    }

    @SuppressWarnings("unchecked")
    private static void applyBranchChange(Object obj, Change change) {
        if (obj instanceof List) {
            applyArrayChange((List<Object>) obj, change);
        } else if (obj instanceof Map) {
            applyChangeset(obj, change.getChanges());
        }
    }

    @SuppressWarnings("unchecked")
    private static void applyArrayChange(List<Object> arr, Change change) {
        List<Change> changes = change.getChanges();
        String embeddedKey = change.getEmbeddedKey();
        
        if ("$index".equals(embeddedKey)) {
            changes = new ArrayList<>(changes);
            changes.sort((a, b) -> {
                if (a.getType() == Operation.REMOVE && b.getType() == Operation.REMOVE) {
                    return Integer.compare(Integer.parseInt(b.getKey()), Integer.parseInt(a.getKey()));
                }
                if (a.getType() == Operation.REMOVE) return -1;
                if (b.getType() == Operation.REMOVE) return 1;
                return Integer.compare(Integer.parseInt(a.getKey()), Integer.parseInt(b.getKey()));
            });
        }

        for (Change subchange : changes) {
            if (subchange.getValue() != null || subchange.getType() == Operation.REMOVE || 
                (subchange.getValue() == null && subchange.getType() == Operation.ADD)) {
                applyLeafChange(arr, subchange, embeddedKey);
            } else {
                Object element = null;
                if ("$index".equals(embeddedKey)) {
                    int index = Integer.parseInt(subchange.getKey());
                    if (index >= 0 && index < arr.size()) {
                        element = arr.get(index);
                    }
                } else if ("$value".equals(embeddedKey)) {
                    int index = arr.indexOf(subchange.getKey());
                    if (index != -1) {
                        element = arr.get(index);
                    }
                } else {
                    for (Object item : arr) {
                        if (item instanceof Map) {
                            Map<String, Object> itemMap = (Map<String, Object>) item;
                            Object keyValue = itemMap.get(embeddedKey);
                            if (keyValue != null && keyValue.toString().equals(subchange.getKey())) {
                                element = item;
                                break;
                            }
                        }
                    }
                }
                if (element != null) {
                    applyChangeset(element, subchange.getChanges());
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void revertLeafChange(Object obj, Change change) {
        Operation type = change.getType();
        String key = change.getKey();
        Object value = change.getValue();
        Object oldValue = change.getOldValue();
        
        // Special handling for $root key
        if ("$root".equals(key)) {
            if (obj instanceof Map) {
                Map<String, Object> objMap = (Map<String, Object>) obj;
                switch (type) {
                    case ADD:
                        objMap.clear();
                        break;
                    case UPDATE:
                        objMap.clear();
                        if (oldValue instanceof Map) {
                            objMap.putAll((Map<String, Object>) oldValue);
                        }
                        break;
                    case REMOVE:
                        if (value instanceof Map) {
                            objMap.putAll((Map<String, Object>) value);
                        }
                        break;
                }
            }
            return;
        }
        
        switch (type) {
            case ADD:
                removeKey(obj, key, "$index");
                break;
            case UPDATE:
                modifyKeyValue(obj, key, oldValue);
                break;
            case REMOVE:
                addKeyValue(obj, key, value, null);
                break;
        }
    }

    @SuppressWarnings("unchecked")
    private static void revertBranchChange(Object obj, Change change) {
        if (obj instanceof List) {
            revertArrayChange((List<Object>) obj, change);
        } else if (obj instanceof Map) {
            Map<String, Object> objMap = (Map<String, Object>) obj;
            revertChangeset(objMap.get(change.getKey()), change.getChanges());
        }
    }

    @SuppressWarnings("unchecked")
    private static void revertArrayChange(List<Object> arr, Change change) {
        for (Change subchange : change.getChanges()) {
            if (subchange.getValue() != null || subchange.getType() == Operation.REMOVE) {
                revertLeafChange(arr, subchange);
            } else {
                Object element = null;
                String embeddedKey = change.getEmbeddedKey();
                
                if ("$index".equals(embeddedKey)) {
                    int index = Integer.parseInt(subchange.getKey());
                    if (index >= 0 && index < arr.size()) {
                        element = arr.get(index);
                    }
                } else if ("$value".equals(embeddedKey)) {
                    int index = arr.indexOf(subchange.getKey());
                    if (index != -1) {
                        element = arr.get(index);
                    }
                } else {
                    for (Object item : arr) {
                        if (item instanceof Map) {
                            Map<String, Object> itemMap = (Map<String, Object>) item;
                            Object keyValue = itemMap.get(embeddedKey);
                            if (keyValue != null && keyValue.toString().equals(subchange.getKey())) {
                                element = item;
                                break;
                            }
                        }
                    }
                }
                if (element != null) {
                    revertChangeset(element, subchange.getChanges());
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void removeKey(Object obj, String key, String embeddedKey) {
        if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            if ("$index".equals(embeddedKey)) {
                try {
                    int index = Integer.parseInt(key);
                    if (index >= 0 && index < list.size()) {
                        list.remove(index);
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Warning: Cannot parse key '" + key + "' as index for array removal");
                    return;
                }
            } else {
                int index = indexOfItemInArray(list, embeddedKey, key);
                if (index == -1) {
                    System.out.println("Warning: Element with key '" + embeddedKey + "' and value '" + key + "' could not be found in the array");
                    return;
                }
                list.remove(index);
            }
        } else if (obj instanceof Map) {
            ((Map<String, Object>) obj).remove(key);
        }
    }

    @SuppressWarnings("unchecked")
    private static int indexOfItemInArray(List<Object> arr, String key, String value) {
        if ("$value".equals(key)) {
            return arr.indexOf(value);
        }
        for (int i = 0; i < arr.size(); i++) {
            Object item = arr.get(i);
            if (item instanceof Map) {
                Map<String, Object> itemMap = (Map<String, Object>) item;
                Object itemValue = itemMap.get(key);
                if (itemValue != null && itemValue.toString().equals(value)) {
                    return i;
                }
            }
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    private static void modifyKeyValue(Object obj, String key, Object value) {
        if (obj instanceof Map) {
            ((Map<String, Object>) obj).put(key, value);
        }
    }

    @SuppressWarnings("unchecked")
    private static void addKeyValue(Object obj, String key, Object value, String embeddedKey) {
        if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            if ("$index".equals(embeddedKey)) {
                try {
                    int index = Integer.parseInt(key);
                    list.add(index, value);
                } catch (NumberFormatException e) {
                    System.out.println("Warning: Cannot parse key '" + key + "' as index for array insertion, appending instead");
                    list.add(value);
                }
            } else {
                list.add(value);
            }
        } else if (obj instanceof Map) {
            ((Map<String, Object>) obj).put(key, value);
        }
    }

    private static String[] handleEmbeddedKey(String embeddedKey, Change obj, String path) {
        if ("$index".equals(embeddedKey)) {
            return new String[]{path + "[" + obj.getKey() + "]"};
        } else if ("$value".equals(embeddedKey)) {
            String newPath = path + "[?(@=='" + obj.getKey() + "')]";
            return new String[]{newPath, "atomic"};
        } else {
            return new String[]{JsonDiffUtils.filterExpression(path, embeddedKey, obj.getKey())};
        }
    }
}