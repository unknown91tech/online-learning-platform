A function is a named block of code you can run as often as you like. It takes inputs (**parameters**) and can give back a result with `return`.

```
def average(numbers):
    return sum(numbers) / len(numbers)

print(average([72, 91, 85]))   # 82.66...
```

## Parameters and arguments

The names in the definition are parameters; the values you pass when calling are arguments. Parameters can have default values:

```
def greet(name, greeting="Hello"):
    return f"{greeting}, {name}!"

greet("Mia")              # "Hello, Mia!"
greet("Arjun", "Welcome") # "Welcome, Arjun!"
```

## return versus print

`print` only shows a value on the screen. `return` hands the value back to the code that called the function, so it can be stored or used in a calculation:

```
def passed(points, max_points, pass_mark=0.5):
    return points >= max_points * pass_mark

if passed(42, 80):
    print("Well done")
```

A function without `return` gives back `None`.

## Scope

Variables created inside a function exist only inside it. Pass values in as parameters and get results out with `return` instead of changing variables outside the function.

## Good functions

- Do one job and give the function a name that says what that job is: `calculate_grade`, not `do_stuff`.
- Keep them short enough to read without scrolling.
- Test them with a few example inputs, including edge cases such as an empty list. What should `average([])` do?
