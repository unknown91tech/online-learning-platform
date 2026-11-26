Inheritance lets one class reuse and extend another. The general class is the **superclass**; the more specific class is the **subclass** and is declared with `extends`.

## A small example

```
public abstract class Lesson {
    private final String title;

    protected Lesson(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public abstract int minutes();
}

public class VideoLesson extends Lesson {
    private final int seconds;

    public VideoLesson(String title, int seconds) {
        super(title);            // runs the Lesson constructor first
        this.seconds = seconds;
    }

    @Override
    public int minutes() {
        return (seconds + 59) / 60;
    }
}
```

`VideoLesson` gets `getTitle()` for free and must provide its own `minutes()`, because the method is `abstract` in `Lesson`. A `TextLesson` could calculate minutes from its word count instead.

## Polymorphism

Code that works with the superclass type works with every subclass:

```
List<Lesson> lessons = List.of(new VideoLesson("Intro", 150), new TextLesson("Setup", 900));
for (Lesson lesson : lessons) {
    System.out.println(lesson.getTitle() + ": " + lesson.minutes() + " min");
}
```

The loop does not know which kind of lesson it has. At run time Java calls the `minutes()` of the actual object. That is **polymorphism**: one call, different behaviour depending on the object.

## Rules worth remembering

- A class can extend only **one** class, but implement many interfaces.
- `super(...)` must be the first line of a subclass constructor.
- `@Override` asks the compiler to check that you really override a method; use it every time.
- Use inheritance for a true "is a" relationship (a VideoLesson **is a** Lesson). If you only want to reuse some code, put an object inside instead (composition).
