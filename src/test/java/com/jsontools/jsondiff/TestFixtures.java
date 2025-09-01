package com.jsontools.jsondiff;

import java.util.*;

/**
 * Test fixtures for JSON diff tests - Java port of the TypeScript fixtures.
 */
public class TestFixtures {

    public static Map<String, Object> oldObj() {
        Map<String, Object> obj = new HashMap<>();
        obj.put("name", "joe");
        obj.put("age", 55);
        obj.put("mixed", 10);
        
        Map<String, Object> nested = new HashMap<>();
        nested.put("inner", 1);
        obj.put("nested", nested);
        
        obj.put("empty", null); // undefined becomes null in Java
        obj.put("date", new Date(1413199980000L)); // October 13, 2014 11:13:00Z
        
        List<Object> coins = Arrays.asList(2, 5);
        obj.put("coins", coins);
        
        List<Object> toys = Arrays.asList("car", "doll", "car");
        obj.put("toys", toys);
        
        List<Object> pets = Arrays.asList(null, null);
        obj.put("pets", pets);
        
        List<Object> children = new ArrayList<>();
        
        Map<String, Object> kid1 = new HashMap<>();
        kid1.put("name", "kid1");
        kid1.put("age", 1);
        
        List<Object> subset = new ArrayList<>();
        Map<String, Object> subset1 = new HashMap<>();
        subset1.put("id", 1);
        subset1.put("value", "haha");
        subset.add(subset1);
        
        Map<String, Object> subset2 = new HashMap<>();
        subset2.put("id", 2);
        subset2.put("value", "hehe");
        subset.add(subset2);
        
        kid1.put("subset", subset);
        children.add(kid1);
        
        Map<String, Object> kid2 = new HashMap<>();
        kid2.put("name", "kid2");
        kid2.put("age", 2);
        children.add(kid2);
        
        obj.put("children", children);
        
        return obj;
    }

    public static Map<String, Object> newObj() {
        Map<String, Object> obj = new HashMap<>();
        obj.put("name", "smith");
        obj.put("mixed", "10");
        
        Map<String, Object> nested = new HashMap<>();
        nested.put("inner", 2);
        obj.put("nested", nested);
        
        obj.put("date", new Date(1413113580000L)); // October 12, 2014 11:13:00Z
        
        List<Object> coins = Arrays.asList(2, 5, 1);
        obj.put("coins", coins);
        
        List<Object> toys = new ArrayList<>();
        obj.put("toys", toys);
        
        List<Object> pets = new ArrayList<>();
        obj.put("pets", pets);
        
        List<Object> children = new ArrayList<>();
        
        Map<String, Object> kid3 = new HashMap<>();
        kid3.put("name", "kid3");
        kid3.put("age", 3);
        children.add(kid3);
        
        Map<String, Object> kid1 = new HashMap<>();
        kid1.put("name", "kid1");
        kid1.put("age", 0);
        
        List<Object> subset = new ArrayList<>();
        Map<String, Object> subset1 = new HashMap<>();
        subset1.put("id", 1);
        subset1.put("value", "heihei");
        subset.add(subset1);
        kid1.put("subset", subset);
        children.add(kid1);
        
        Map<String, Object> kid2 = new HashMap<>();
        kid2.put("name", "kid2");
        kid2.put("age", 2);
        children.add(kid2);
        
        obj.put("children", children);
        
        return obj;
    }

    public static List<Change> expectedChangeset() {
        List<Change> changes = new ArrayList<>();
        
        changes.add(new Change(Operation.UPDATE, "name", "smith", "joe"));
        changes.add(new Change(Operation.REMOVE, "mixed", 10));
        changes.add(new Change(Operation.ADD, "mixed", "10"));
        
        Change nestedChange = new Change();
        nestedChange.setType(Operation.UPDATE);
        nestedChange.setKey("nested");
        List<Change> nestedChanges = Arrays.asList(
            new Change(Operation.UPDATE, "inner", 2, 1)
        );
        nestedChange.setChanges(nestedChanges);
        changes.add(nestedChange);
        
        changes.add(new Change(Operation.UPDATE, "date", 
            new Date(1413113580000L), 
            new Date(1413199980000L)));
        
        Change coinsChange = new Change();
        coinsChange.setType(Operation.UPDATE);
        coinsChange.setKey("coins");
        coinsChange.setEmbeddedKey("$index");
        List<Change> coinChanges = Arrays.asList(
            new Change(Operation.ADD, "2", 1)
        );
        coinsChange.setChanges(coinChanges);
        changes.add(coinsChange);
        
        Change toysChange = new Change();
        toysChange.setType(Operation.UPDATE);
        toysChange.setKey("toys");
        toysChange.setEmbeddedKey("$index");
        List<Change> toyChanges = Arrays.asList(
            new Change(Operation.REMOVE, "0", "car"),
            new Change(Operation.REMOVE, "1", "doll"),
            new Change(Operation.REMOVE, "2", "car")
        );
        toysChange.setChanges(toyChanges);
        changes.add(toysChange);
        
        Change petsChange = new Change();
        petsChange.setType(Operation.UPDATE);
        petsChange.setKey("pets");
        petsChange.setEmbeddedKey("$index");
        List<Change> petChanges = Arrays.asList(
            new Change(Operation.REMOVE, "0", null),
            new Change(Operation.REMOVE, "1", null)
        );
        petsChange.setChanges(petChanges);
        changes.add(petsChange);
        
        // Children changes
        Change childrenChange = new Change();
        childrenChange.setType(Operation.UPDATE);
        childrenChange.setKey("children");
        childrenChange.setEmbeddedKey("name");
        
        Change kid1Change = new Change();
        kid1Change.setType(Operation.UPDATE);
        kid1Change.setKey("kid1");
        
        Change subsetChange = new Change();
        subsetChange.setType(Operation.UPDATE);
        subsetChange.setKey("subset");
        subsetChange.setEmbeddedKey("id");
        
        Change subset1Change = new Change();
        subset1Change.setType(Operation.UPDATE);
        subset1Change.setKey("1");
        subset1Change.setChanges(Arrays.asList(
            new Change(Operation.UPDATE, "value", "heihei", "haha")
        ));
        
        Map<String, Object> removedSubset = new HashMap<>();
        removedSubset.put("id", 2);
        removedSubset.put("value", "hehe");
        
        subsetChange.setChanges(Arrays.asList(
            subset1Change,
            new Change(Operation.REMOVE, "2", removedSubset)
        ));
        
        kid1Change.setChanges(Arrays.asList(
            new Change(Operation.UPDATE, "age", 0, 1),
            subsetChange
        ));
        
        Map<String, Object> kid3Value = new HashMap<>();
        kid3Value.put("name", "kid3");
        kid3Value.put("age", 3);
        
        childrenChange.setChanges(Arrays.asList(
            kid1Change,
            new Change(Operation.ADD, "kid3", kid3Value)
        ));
        changes.add(childrenChange);
        
        changes.add(new Change(Operation.REMOVE, "age", 55));
        changes.add(new Change(Operation.REMOVE, "empty", null));
        
        return changes;
    }

    /**
     * Test cases for different type changes
     */
    public static List<TypeChangeTestCase> assortedDiffs() {
        List<TypeChangeTestCase> cases = new ArrayList<>();
        
        cases.add(new TypeChangeTestCase(
            1, "a",
            Arrays.asList(
                new Change(Operation.REMOVE, "$root", 1),
                new Change(Operation.ADD, "$root", "a")
            ),
            Arrays.asList(
                new Change(Operation.UPDATE, "$root", "a", 1)
            )
        ));
        
        cases.add(new TypeChangeTestCase(
            new ArrayList<>(), null,
            Arrays.asList(
                new Change(Operation.REMOVE, "$root", new ArrayList<>()),
                new Change(Operation.ADD, "$root", null)
            ),
            Arrays.asList(
                new Change(Operation.UPDATE, "$root", null, new ArrayList<>())
            )
        ));
        
        cases.add(new TypeChangeTestCase(
            new HashMap<>(), null,
            Arrays.asList(
                new Change(Operation.REMOVE, "$root", new HashMap<>()),
                new Change(Operation.ADD, "$root", null)
            ),
            Arrays.asList(
                new Change(Operation.UPDATE, "$root", null, new HashMap<>())
            )
        ));
        
        cases.add(new TypeChangeTestCase(
            null, null,
            Arrays.asList(),
            Arrays.asList()
        ));
        
        return cases;
    }

    public static class TypeChangeTestCase {
        private final Object oldVal;
        private final Object newVal;
        private final List<Change> expectedReplacement;
        private final List<Change> expectedUpdate;

        public TypeChangeTestCase(Object oldVal, Object newVal, List<Change> expectedReplacement, List<Change> expectedUpdate) {
            this.oldVal = oldVal;
            this.newVal = newVal;
            this.expectedReplacement = expectedReplacement;
            this.expectedUpdate = expectedUpdate;
        }

        public Object getOldVal() { return oldVal; }
        public Object getNewVal() { return newVal; }
        public List<Change> getExpectedReplacement() { return expectedReplacement; }
        public List<Change> getExpectedUpdate() { return expectedUpdate; }
    }
}