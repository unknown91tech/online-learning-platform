# Requirements checklist

Where each exam requirement is implemented. Paths are relative to `backend/src/main/java/com/elearning/`
unless noted. Use this for the report and to prepare the Q&A.

## SDP project – minimum requirements

| Requirement | Where | How to show it |
|---|---|---|
| Data validation (e.g. time ranges) | `common/Validate.java`, `model/Course.java` (`update`, `requireDeadlineInsideCourse`), `model/Submission.java` (`grade`), `importer/ExcelImporter.java`, Bean Validation on DTOs in `web/dto/` | grade 150 → error; deadline outside course → error; import file with errors |
| Inheritance | `model/User.java` → `Student`, `Instructor`, `Admin`; `model/Lesson.java` → `VideoLesson`, `TextLesson`; `exception/AppException.java` → 5 subclasses | class diagram in `docs/architecture.md` |
| Security (passwords) | `security/SecurityConfig.java` (BCrypt, roles, session cookie), `web/AuthController.java`, `security/LoginAttempts.java` (5 wrong passwords → 429), `security/StaleSessionFilter.java` (password reset ends sessions) | `users.password_hash` column contains only `$2a$...` hashes |
| Read/write database | `repository/*` (JPA), `query/*` (SQL), Flyway `resources/db/migration/V1__create_schema.sql` | every page |
| Complex queries with joins | `query/ProgressQueries.java` (#1 my courses, #3 certificate eligibility), `query/InstructorQueries.java` (#2 gradebook, #4 course stats), `query/CatalogQueries.java` (catalog with aggregates), `query/AdminQueries.java` | show the SQL in the presentation |
| Data model / E/R diagram | `docs/architecture.md` section 5, Flyway schema | |
| UI with CRUD | Next.js: instructor course editor (create/read/update/delete courses, modules, lessons, assignments), admin users | live demo |
| Weekly progress reports | (team) | |
| ~10-page report, presentation, Q&A | (team) | |

## PRG exam

| Requirement | Where |
|---|---|
| Java application logic | everything under `backend/` |
| Excel import | `importer/ExcelImporter.java` (Apache POI), `importer/ImportService.java`, admin page "Import from Excel" |
| Class model with inheritance | see above |
| ~10,000 records | `importer/SampleDataGenerator.java`, `data/elearning-data-10000.xlsx` (10k students, 30k enrollments) |
| Load, search, filter, sort via UI | Courses page (`/courses`), admin users table – done in SQL by the backend |
| AI practice quiz (extra) | `ai/QuizGenerator.java` (interface), `ai/OpenAiCompatibleQuizGenerator.java`, `ai/QuizValidator.java`, `service/QuizService.java`, `service/PendingQuiz.java`, `frontend/components/LessonQuiz.tsx` |
| Different search/sort algorithms + performance | `algorithms/` (`LinearSearch`, `BinarySearch`, `HashIndexSearch`, `BubbleSort`, `MergeSort`, `JavaListSort`), `BenchmarkService`, admin page "Performance" |
| Optional: database, HTML UI | PostgreSQL/Supabase, Next.js |

## Topic: Online Learning Platform

| Feature | Where |
|---|---|
| Enroll in courses | `service/StudentService.enroll` (not ended, no duplicates; DB `UNIQUE(student_id, course_id)`) |
| Watch lessons | `frontend/components/LessonContent.tsx` (mp4 player / YouTube embed), `StudentService.completeLesson` |
| Submit assignments | `StudentService.submit` (late flag, update until graded) |
| Track progress | `ProgressQueries.coursesOfStudent`, progress bars in "My courses" and the learn view |
| Instructors create content | `service/InstructorService.java`, `frontend/app/instructor/courses/[id]/page.tsx`; instructors can sign up themselves (`AuthService.register`); deleting a course with students archives it (`Course.archive()`, Flyway `V3__archive_courses.sql`) |
| Grade submissions | `InstructorService.grade`, `frontend/app/instructor/courses/[id]/gradebook/page.tsx` |
| Modules, deadlines | `model/CourseModule.java`, `model/Assignment.java` |
| Completion verification + certificates | `service/CertificateService.checkAndIssue`, `model/CompletionStatus.java`, public `/verify/{code}` page |

## OOP concepts – where to point in Q&A

| Concept | Example |
|---|---|
| Encapsulation | `Submission.grade()` is the only way to set a grade; `Enrollment` has no `setStatus()`; `User.passwordHash` holds only the hash |
| Inheritance | `User` / `Lesson` / `AppException` hierarchies |
| Abstraction | abstract `User.getRole()`, `Lesson.validateContent()`; interfaces `StudentSearch`, `Sorter<T>` |
| Polymorphism | `lesson.changeContent(...)` validates a URL or a text depending on the subclass; `AppException.getStatus()`; benchmark loop over `StudentSearch` |
| Composition | `Course` → `CourseModule` → `Lesson` (cascade delete) |
| Factory | `InstructorService.createLesson`, `AdminService.createUser`, `Certificate.issueFor` |
| Enums | `Role`, `EnrollmentStatus`, `LessonType` |
| Records / generics | DTOs in `web/dto/`, `PageResult<T>`, `Sorter<T>` |

## Tests

`backend/src/test/java/com/elearning/` – 18 JUnit tests: domain rules (dates, grades, late flag, pass mark,
completion rule), search/sort algorithms, Excel importer validation. Run with `mvn test`.
