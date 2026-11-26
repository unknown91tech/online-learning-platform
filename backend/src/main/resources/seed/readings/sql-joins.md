Normalised data is spread over several tables. **JOIN** brings it back together, and **GROUP BY** summarises it.

## INNER JOIN

Returns only rows that have a match in both tables:

```
SELECT s.name, c.title
FROM enrollment e
JOIN student s ON s.id = e.student_id
JOIN course  c ON c.id = e.course_id;
```

Students without any enrolment do not appear.

## LEFT JOIN

Keeps every row of the left table, even without a match. Missing values become NULL:

```
SELECT c.title, e.student_id
FROM course c
LEFT JOIN enrollment e ON e.course_id = c.id;
```

A course with no students still appears, with `student_id` NULL.

## GROUP BY and aggregate functions

GROUP BY puts rows into groups; functions like `COUNT`, `AVG`, `MIN` and `MAX` calculate one value per group:

```
SELECT c.title, COUNT(e.student_id) AS students
FROM course c
LEFT JOIN enrollment e ON e.course_id = c.id
GROUP BY c.title;
```

`COUNT(e.student_id)` counts only non-NULL values, so empty courses show 0.

## HAVING

WHERE filters rows **before** grouping; HAVING filters groups **after** grouping:

```
SELECT c.title, AVG(s.grade) AS average_grade
FROM submission s
JOIN assignment a ON a.id = s.assignment_id
JOIN course c     ON c.id = a.course_id
WHERE s.grade IS NOT NULL
GROUP BY c.title
HAVING AVG(s.grade) >= 70;
```

This lists only courses whose graded work averages at least 70 points.

## Checklist

- Every column in SELECT is either in GROUP BY or inside an aggregate function.
- Use LEFT JOIN when "nothing" is a valid answer (a course with no students).
- Put row conditions in WHERE and group conditions in HAVING.
