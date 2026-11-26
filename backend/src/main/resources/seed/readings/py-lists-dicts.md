Lists and dictionaries are Python's two workhorse collections.

## Lists: values in order

```
scores = [72, 91, 85]
scores.append(64)       # add at the end
scores[0]               # 72, the first item
scores[-1]              # 64, the last item
len(scores)             # 4
scores.sort()           # [64, 72, 85, 91]
```

Lists keep their order and can contain the same value more than once. Use them for sequences: lessons in a course, rows from a file.

## Dictionaries: values by key

```
ages = {"Mia": 23, "Arjun": 25}
ages["Lena"] = 22        # add or replace
ages["Mia"]              # 23
ages.get("Tom", 0)       # 0, because Tom is not in the dictionary
"Arjun" in ages          # True
```

Each key appears once. Looking up a key is fast, no matter how big the dictionary is. Use a dictionary when you want to find something by its name or id.

## Looping over them

```
for score in scores:
    print(score)

for name, age in ages.items():
    print(f"{name} is {age}")
```

## Putting them together: counting

```
def count_grades(letters):
    counts = {}
    for letter in letters:
        counts[letter] = counts.get(letter, 0) + 1
    return counts

count_grades(["A", "B", "A", "C", "B", "A"])
# {'A': 3, 'B': 2, 'C': 1}
```

A loop that fills a dictionary is one of the most useful patterns in Python. You will need it for this module's assignment.
