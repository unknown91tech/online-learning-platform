# Architecture

Diagrams are written in Mermaid. GitHub renders them directly; for slides or the report, paste them into
[mermaid.live](https://mermaid.live) or draw.io (Arrange → Insert → Advanced → Mermaid) and export as PNG.

## 1. Layers

Each layer only talks to the layer directly below it. The browser never touches the database; controllers
never contain SQL; all business rules live in the Java service and model classes.

```mermaid
flowchart TD
    B["Browser"] --> N["Next.js frontend (port 3000)<br/>pages, forms, tables"]
    N -->|"/api/* forwarded, JSON over HTTP"| C["REST controllers<br/>Spring Boot (port 8080)"]
    C --> S["Service layer<br/>business rules + validation"]
    S --> M["Domain model<br/>User, Course, Lesson, Submission ..."]
    S --> R["Spring Data JPA repositories<br/>simple CRUD"]
    S --> Q["Query classes<br/>hand-written SQL joins"]
    S --> H["Helpers<br/>BCrypt, Excel importer, search/sort algorithms"]
    R --> DB[("PostgreSQL on Supabase<br/>schema elearning, Flyway")]
    Q --> DB
```

## 2. Data flow of the Excel import

```mermaid
flowchart TD
    G["SampleDataGenerator<br/>fake data, fixed seed"] --> X["Excel workbook<br/>one sheet per table"]
    X --> I["ExcelImporter (Apache POI)<br/>row -> record"]
    I --> V{"Row valid?"}
    V -- no --> E["Rejected rows<br/>sheet + row + reason"]
    V -- yes --> P["ImportService<br/>one transaction, JDBC batches of 500"]
    P --> DB[("PostgreSQL")]
    DB --> A["Benchmark: lists + HashMap index<br/>search and sort timings"]
```

## 3. User journey (core business rule)

```mermaid
flowchart TD
    L["Log in<br/>BCrypt hash checked"] --> EN["Enroll<br/>course not ended, no duplicate"]
    EN --> CL["Complete lessons<br/>progress saved per lesson"]
    CL --> SU["Submit assignment<br/>late flag after deadline"]
    SU --> GR["Instructor grades<br/>0..maxPoints only"]
    GR --> D{"All lessons done<br/>and all assignments passed?"}
    CL --> D
    D -- no --> CL
    D -- yes --> CE["Certificate issued<br/>unique verification code"]
```

## 4. Class diagram (domain model)

```mermaid
classDiagram
    class User {
        <<abstract>>
        -Long id
        -String firstName
        -String lastName
        -String email
        -String passwordHash
        +getRole()* Role
        +rename(first, last)
        +changeEmail(email)
        +isActivated() boolean
    }
    class Student {
        -LocalDate dateOfBirth
    }
    class Instructor {
        -String department
    }
    class Admin
    User <|-- Student
    User <|-- Instructor
    User <|-- Admin

    class Course {
        -String title
        -String category
        -LocalDate startDate
        -LocalDate endDate
        -int passMarkPercent
        +update(...)
        +addModule(title) CourseModule
        +addAssignment(...) Assignment
        +requireDeadlineInsideCourse(deadline)
        +hasEnded() boolean
    }
    class CourseModule {
        -String title
        -int orderIndex
        +addLesson(lesson)
    }
    class Lesson {
        <<abstract>>
        -String title
        -int durationMin
        +getType()* LessonType
        +getMainContent()* String
        +validateContent()*
        +changeContent(content)*
    }
    class VideoLesson {
        -String videoUrl
    }
    class TextLesson {
        -String content
    }
    Lesson <|-- VideoLesson
    Lesson <|-- TextLesson

    class Assignment {
        -Instant deadline
        -int maxPoints
        +isPastDeadline(t)
        +getPassPoints()
    }
    class Enrollment {
        -EnrollmentStatus status
        +complete()
        +drop()
        +reactivate()
    }
    class LessonProgress {
        -Instant completedAt
    }
    class Submission {
        -String content
        -boolean late
        -Integer grade
        +grade(points, feedback)
        +isPassed()
    }
    class Certificate {
        -String verificationCode
        +issueFor(enrollment)$
    }

    Instructor "1" --> "*" Course : teaches
    Course "1" *-- "*" CourseModule
    CourseModule "1" *-- "*" Lesson
    Course "1" *-- "*" Assignment
    Student "1" --> "*" Enrollment
    Course "1" --> "*" Enrollment
    Enrollment "1" --> "0..1" Certificate
    Student "1" --> "*" LessonProgress
    Lesson "1" --> "*" LessonProgress
    Student "1" --> "*" Submission
    Assignment "1" --> "*" Submission
```

Other interfaces / inheritance in the code:

- `AppException` (abstract) → `ValidationException` (400), `NotFoundException` (404), `ForbiddenException` (403), `ConflictException` (409), `TooManyRequestsException` (429), `ServiceUnavailableException` (503)
- `StudentSearch` interface → `LinearSearch`, `BinarySearch`, `HashIndexSearch`
- `Sorter<T>` interface → `BubbleSort`, `MergeSort`, `JavaListSort`
- `QuizGenerator` interface → `OpenAiCompatibleQuizGenerator` (AI practice quiz; tests use a fake)

## 5. E/R diagram (database)

Inheritance is mapped with **single-table inheritance**: all users in `users` (column `role`), all lessons in
`lesson` (column `lesson_type`).

```mermaid
erDiagram
    USERS ||--o{ COURSE : "teaches"
    COURSE ||--o{ MODULE : "has"
    MODULE ||--o{ LESSON : "has"
    COURSE ||--o{ ASSIGNMENT : "has"
    USERS ||--o{ ENROLLMENT : "enrolls"
    COURSE ||--o{ ENROLLMENT : "has"
    ENROLLMENT ||--o| CERTIFICATE : "earns"
    USERS ||--o{ LESSON_PROGRESS : "completes"
    LESSON ||--o{ LESSON_PROGRESS : "is completed in"
    USERS ||--o{ SUBMISSION : "submits"
    ASSIGNMENT ||--o{ SUBMISSION : "receives"

    USERS {
        bigint id PK
        varchar role "STUDENT | INSTRUCTOR | ADMIN"
        varchar first_name
        varchar last_name
        varchar email UK
        varchar password_hash "BCrypt, NULL = not activated"
        date date_of_birth
        varchar department
    }
    COURSE {
        bigint id PK
        varchar title
        varchar category
        bigint instructor_id FK
        date start_date
        date end_date "CHECK end >= start"
        int pass_mark_percent
        boolean archived "hidden from catalog, V3"
    }
    MODULE {
        bigint id PK
        bigint course_id FK
        varchar title
        int order_index
    }
    LESSON {
        bigint id PK
        bigint module_id FK
        varchar lesson_type "VIDEO | TEXT"
        varchar title
        int duration_min
        text video_url
        text content
    }
    ASSIGNMENT {
        bigint id PK
        bigint course_id FK
        varchar title
        timestamptz deadline
        int max_points "CHECK > 0"
    }
    ENROLLMENT {
        bigint id PK
        bigint student_id FK
        bigint course_id FK "UNIQUE(student, course)"
        varchar status
        timestamptz enrolled_at
    }
    LESSON_PROGRESS {
        bigint id PK
        bigint student_id FK
        bigint lesson_id FK "UNIQUE(student, lesson)"
        timestamptz completed_at
    }
    SUBMISSION {
        bigint id PK
        bigint assignment_id FK
        bigint student_id FK "UNIQUE(assignment, student)"
        text content
        boolean late
        int grade
        text feedback
    }
    CERTIFICATE {
        bigint id PK
        bigint enrollment_id FK "UNIQUE"
        varchar verification_code UK
        timestamptz issued_at
    }
```

## 6. Request example: submitting an assignment

```mermaid
sequenceDiagram
    participant UI as Next.js page
    participant C as StudentController
    participant S as StudentService
    participant M as Submission (model)
    participant DB as PostgreSQL
    UI->>C: POST /api/student/assignments/12/submission {content}
    C->>S: submit(12, content)
    S->>DB: is the student enrolled? existing submission?
    S->>M: new Submission(...) - computes late flag from deadline
    S->>DB: INSERT submission
    C-->>UI: 200 {late: true, grade: null, ...}
```

## 7. Security decisions

- Passwords: BCrypt (salted, slow on purpose). Only the hash is stored; it is never sent to the frontend.
- Login creates a server-side session; the browser gets an **httpOnly** (JavaScript cannot read it),
  **SameSite=Strict** cookie. A new session id is created at login (session-fixation protection).
- CSRF tokens are disabled for this JSON API because the cookie is SameSite=Strict and the frontend calls the
  API through the same origin (Next.js proxy).
- Authorization twice: URL prefix per role in `SecurityConfig` **and** ownership checks in the services
  (an instructor can only change their own courses).
- All SQL uses parameters (`:name` / `?`) – no string concatenation of user input; ORDER BY uses a whitelist.
- Database password only in environment variables, never in Git.
