Normalisation is a way of designing tables so that every fact is stored **once**. When a fact is stored in several places, the copies drift apart: you update one row and forget another. That is called an **update anomaly**.

## Starting point

Imagine one big table of enrolments:

```
student_id | student_name | course_id | course_title | instructor
1          | Mia          | 10        | Java         | Laura
1          | Mia          | 11        | SQL          | Laura
2          | Arjun        | 10        | Java         | Laura
```

"Java is taught by Laura" is stored twice. If the course gets a new instructor, every row must change.

## First normal form (1NF)

Every column holds a single, atomic value, and there are no repeating groups. A column like `courses = "Java, SQL"` breaks 1NF; give each course its own row instead.

## Second normal form (2NF)

The table is in 1NF and every non-key column depends on the **whole** key. In the table above the key is (student_id, course_id), but `student_name` depends only on student_id. Move it into a `student` table.

## Third normal form (3NF)

The table is in 2NF and no non-key column depends on another non-key column. `instructor` depends on `course_id`, not on the enrolment. Move it into a `course` table.

## Result

```
student(id, name)
course(id, title, instructor)
enrollment(student_id, course_id)
```

Each fact now lives in one place, and joins bring the data back together when you need it.

## In practice

Aim for 3NF by default. Sometimes teams denormalise on purpose for speed, for example by storing a count, but they do it knowingly and keep the copy up to date in code.
