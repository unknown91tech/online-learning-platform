Loops repeat a block of code. Python has two: `for` and `while`. The repeated block is the indented code under the loop line.

## for: go through a sequence

```
courses = ["Java", "SQL", "Python"]
for course in courses:
    print("Enrolled in", course)
```

`range` gives you a sequence of numbers:

```
for week in range(1, 4):      # 1, 2, 3 (the end is not included)
    print("Week", week)
```

Use `for` when you know what you are looping over.

## while: repeat while a condition is true

```
attempts = 0
password = ""
while password != "secret" and attempts < 3:
    password = input("Password: ")
    attempts += 1
```

Use `while` when you do not know in advance how many rounds you need. Make sure something inside the loop changes the condition, or it will run forever.

## break and continue

- `break` leaves the loop immediately.
- `continue` skips the rest of this round and starts the next one.

```
for grade in [72, 0, 91, 45]:
    if grade == 0:
        continue          # not graded yet, skip it
    if grade < 50:
        print("Found a failed assignment")
        break
```

## A common pattern: totals

```
grades = [72, 91, 85]
total = 0
for grade in grades:
    total += grade
print("Average:", total / len(grades))
```

Python also has the built-in functions `sum`, `min` and `max`, so `sum(grades) / len(grades)` does the same in one line.
