A variable is a name that points to a value. In Python you create one simply by assigning to it; there is no type declaration.

```
name = "Mia"
age = 23
height = 1.68
is_student = True
```

## The basic data types

- `int`: whole numbers, such as `23` or `-4`.
- `float`: decimal numbers, such as `1.68`.
- `str`: text, written in quotes: `"Mia"` or `'Mia'`.
- `bool`: `True` or `False`.

Python works out the type from the value. `type(age)` tells you which one you have.

## Types can change

A variable can point to a value of another type later:

```
score = 10
score = "ten"   # allowed, but usually a sign of confusing code
```

Keep one type per variable to make your code easy to follow.

## Converting between types

```
age_text = input("How old are you? ")   # input always returns a str
age = int(age_text)                      # convert to a number
print("Next year you will be", age + 1)
```

Mixing types without converting raises an error: `"Age: " + 23` fails, but `"Age: " + str(23)` or an f-string works:

```
print(f"{name} is {age} years old")
```

## Naming rules

- Use lowercase words separated by underscores: `total_points`.
- Names cannot start with a number and cannot be keywords such as `class` or `for`.
- Choose names that say what the value means: `seconds_left`, not `x`.
