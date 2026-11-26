Most programs work with groups of values. Java's collections framework gives you three main shapes: a **List**, a **Set** and a **Map**. Picking the right one is mostly about how you will access the data.

## List: ordered, duplicates allowed

```
List<String> names = new ArrayList<>();
names.add("Mia");
names.add("Arjun");
names.add("Mia");          // allowed
String first = names.get(0); // access by position
```

Use a list when order matters or you access items by index. `ArrayList` is the default choice.

## Set: no duplicates

```
Set<String> tags = new HashSet<>();
tags.add("java");
tags.add("java");          // ignored, already present
boolean known = tags.contains("java"); // fast check
```

Use a set to remove duplicates or to ask "is this value present?" quickly. `HashSet` has no order; `TreeSet` keeps values sorted.

## Map: look up a value by its key

```
Map<String, Integer> grades = new HashMap<>();
grades.put("Mia", 85);
grades.put("Arjun", 72);
int miaGrade = grades.get("Mia");
grades.getOrDefault("Lena", 0); // 0 if Lena has no grade
```

Each key appears once; putting the same key again replaces the value.

## Which one should I use?


- **List**: keeps insertion order, allows duplicates, finding a value means scanning the list (slow for big lists).
- **Set**: no duplicates, `contains` is fast with `HashSet`.
- **Map**: finds a value by key in constant time on average with `HashMap`.

Always declare the variable with the interface (`List`, `Set`, `Map`) and choose the implementation on the right side. Then you can switch from `ArrayList` to `LinkedList` later without changing the rest of your code.
