# eLearn – Online Learning Platform

SRH Hochschule Heidelberg · exam project · topic #4 "Online Learning Platform"
Team: Anadi, Rishab, Jay, Vaibhav, Om, Heba

Students enroll in courses, watch lessons, submit assignments and track their progress. Instructors
create content and grade submissions. When a student has completed every lesson **and** passed every
assignment, a certificate with a public verification code is issued automatically.

| Layer | Technology |
|---|---|
| Frontend | Next.js 15 (React, TypeScript) + Bootstrap 5 |
| Backend | Java 21 + Spring Boot 3.5 (REST API) |
| Data access | Spring Data JPA for simple CRUD + **hand-written SQL** (JdbcTemplate) for the join queries |
| Database | PostgreSQL – hosted on **Supabase** (team) or local (demo backup); schema managed by **Flyway** |
| Security | Spring Security, BCrypt password hashing, httpOnly SameSite session cookie, role-based access |
| Excel | Apache POI (import + sample-data generator) |
| Tests | JUnit 5 |

More detail: [docs/architecture.md](docs/architecture.md) (diagrams) and
[docs/requirements-checklist.md](docs/requirements-checklist.md) (where each exam requirement is implemented).

---

## Repository layout

```
backend/    Spring Boot API (Maven)
  src/main/java/com/elearning/
    model/        domain classes: User -> Student/Instructor/Admin, Lesson -> VideoLesson/TextLesson, ...
    repository/   Spring Data JPA repositories (simple CRUD)
    query/        hand-written SQL join queries (catalog, progress, gradebook, admin)
    service/      business rules (enrollment, submissions, grading, certificates, admin)
    security/     login, BCrypt, roles
    importer/     Excel import (Apache POI) + sample data generator
    algorithms/   linear / binary / HashMap search, bubble / merge sort, benchmark
    web/          REST controllers + DTOs
    seed/         demo accounts and courses for the live demo
  src/main/resources/db/migration/   Flyway SQL files (the database schema)
frontend/   Next.js app (pages in app/, shared components in components/, API client in lib/api.ts)
data/       generated Excel files for the import demo
docs/       architecture, diagrams, requirement checklist
```

---

## Setup (every team member)

Install once: **JDK 21** (Temurin), **Node.js 20+**, **IntelliJ IDEA**, **Git**. Maven is optional (IntelliJ has it built in).

### 1. Database

**Option A – Supabase (shared team database)**

1. One person creates a Supabase project and shares the database password privately (never in Git).
2. Dashboard → **Connect** → **Session pooler**. Note host, port 5432 and user `postgres.<project-ref>`.
3. Set these environment variables (IntelliJ: Run configuration → Environment variables), see [.env.example](.env.example):

```
DB_URL=jdbc:postgresql://aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require
DB_USERNAME=postgres.<project-ref>
DB_PASSWORD=<password>
```

Instead of setting environment variables you can put the three lines into `backend/.env` (git-ignored, read by
Spring Boot at startup). The Supabase URL and publishable/anon key (`NEXT_PUBLIC_SUPABASE_...`) are **not** needed:
the frontend never talks to Supabase directly.

Use the session pooler, not the "direct connection": on the free plan the direct connection is IPv6-only.
Free projects are paused after about a week without activity – open the dashboard before the presentation.

**Option B – local PostgreSQL (backup for the live demo)**

```bash
createdb elearning
```

```
DB_URL=jdbc:postgresql://localhost:5432/elearning
DB_USERNAME=<your local user, e.g. postgres>
DB_PASSWORD=<local password>
```

On the first start, Flyway creates all tables in the schema `elearning`, and the seeder creates demo data.

**Team rules for the shared database**

- Change tables **only** with a new Flyway file (`V2__...sql`, `V3__...sql`) – never by hand in the Supabase dashboard.
- Viewing data and testing queries in the Supabase SQL editor is fine.
- Only Spring Boot talks to the database. Do **not** use Supabase Auth, the Supabase auto-API or `supabase-js` in the frontend.

### 2. Backend (port 8080)

```bash
cd backend
mvn spring-boot:run
```

or open `backend` in IntelliJ and run `ElearningApplication`. Check: http://localhost:8080/api/health

Run the tests:

```bash
cd backend
mvn test
```

### 3. Frontend (port 3000)

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:3000. Next.js forwards `/api/*` to the backend (see `frontend/next.config.mjs`), so the
browser sees one website: the login cookie works and there are no CORS problems.
If the backend runs elsewhere, set `BACKEND_URL` before `npm run dev`.

### 4. AI quiz (optional)

Students can generate a 5-question practice quiz from any lesson ("Generate AI quiz" under the lesson). The backend
sends the lesson text to an AI and keeps the answers on the server until the student submits.
Without a key the app works normally; the quiz button then says AI isn't set up.

1. Get a free key: <https://aistudio.google.com> -> **Get API key** -> **Create API key** (Google account, no card).
2. Add to `backend/.env` (git-ignored, never commit it) and, for the deployed site, to Railway -> Variables:

```
AI_API_KEY=<your key>
AI_MODEL=<a Gemini "flash" model name from AI Studio>
```

3. Restart the backend.

Any OpenAI-compatible provider works by also setting `AI_BASE_URL` (see [.env.example](.env.example)):
Groq `https://api.groq.com/openai/v1/`, OpenRouter `https://openrouter.ai/api/v1/`, or a local Ollama
`http://localhost:11434/v1/` for an offline demo. Limits: 10 quizzes per student per 10 minutes; quizzes are practice
only and are not saved.

---

## Demo accounts

Created automatically on an empty database. All use the password from `app.demo-password` in
`backend/src/main/resources/application.properties` (default `Demo1234!`, override with `DEMO_PASSWORD`).
These are local test accounts only – change the password before deploying anywhere.

| Account | Prepared state |
|---|---|
| `student@elearning.test` (Mia) | Java course: 8 of 9 lessons done, assignment 1 passed, assignment 2 waiting for a grade → completing the last lesson + grading = certificate |
| `student2@elearning.test` (Arjun) | late submission in Java; already has a certificate for Project Management |
| `student3@elearning.test` (Lena) | fresh student, enrolled nowhere |
| `instructor@elearning.test` (Laura) | teaches Java, SQL, Python (new, nobody enrolled yet) and a course that has already ended |
| `instructor2@elearning.test` (Marco) | teaches Project Management |
| `admin@elearning.test` | user management, Excel import, performance benchmark |

To start over with fresh demo data: drop and recreate the database (`dropdb elearning && createdb elearning`)
or, on Supabase, run `DROP SCHEMA elearning CASCADE;` in the SQL editor and restart the backend.

---

## Suggested 15-minute demo

1. **Problem + architecture** (3 min) – slides from `docs/architecture.md`.
2. **Student** (`student@elearning.test`): Courses page: search/filter/sort → open Java course → lesson view →
   complete the last lesson (progress 100 %, still no certificate because assignment 2 is not graded).
3. **Instructor** (`instructor@elearning.test`): Grade submissions → try grade **150** → validation error from Java →
   grade 80 → back as student: **certificate issued** → open it (footer link "Check a certificate" for the public check).
4. **Validation**: try to enroll in "Web Basics" (ended), create an assignment with a deadline outside the course dates.
5. **Admin** (`admin@elearning.test`): "Import from Excel" tab with `data/elearning-data-with-errors.xlsx` → rejected rows with
   reasons; import of 10,000 students (~2 s locally) → Users tab search/filter/sort → **Performance** tab:
   linear vs binary vs HashMap search, bubble vs merge sort.
6. **Code** (2 min): `User` inheritance, `Submission.grade()` encapsulation, `ProgressQueries` join SQL, `BCrypt`.

Note: importing the same file twice rejects every user row the second time ("email already exists") – that is
the duplicate check working. Use a fresh database or a different student count.

---

## REST API (summary)

| Method | Path | Role |
|---|---|---|
| POST | `/api/auth/register` (as student or instructor; `role` field, admin not allowed), `/api/auth/login`, `/api/auth/logout` · GET `/api/auth/me` | everyone |
| GET | `/api/courses?search=&category=&sort=title\|popular\|newest\|startDate&page=&size=` | public |
| GET | `/api/courses/{id}`, `/api/courses/categories`, `/api/certificates/verify/{code}` | public |
| POST / DELETE | `/api/student/courses/{id}/enroll` | student |
| GET | `/api/student/courses`, `/api/student/certificates` | student |
| POST | `/api/student/lessons/{id}/complete`, `/api/student/assignments/{id}/submission` | student |
| POST | `/api/student/lessons/{id}/quiz` (AI practice quiz, no answers), `/api/student/quizzes/{quizId}/submit` (score + answers) | student |
| GET / POST | `/api/instructor/courses` · PUT / DELETE `/api/instructor/courses/{id}` (DELETE archives the course instead if students are enrolled) · PUT `/api/instructor/courses/{id}/restore` | instructor |
| POST / PUT / DELETE | `/api/instructor/courses/{id}/modules`, `/modules/{id}`, `/modules/{id}/lessons`, `/lessons/{id}`, `/courses/{id}/assignments`, `/assignments/{id}` | instructor |
| GET | `/api/instructor/courses/{id}/gradebook?ungradedOnly=`, `/api/instructor/courses/{id}/students` | instructor |
| PUT | `/api/instructor/submissions/{id}/grade` | instructor |
| GET | `/api/admin/stats`, `/api/admin/users?search=&role=&sort=&page=`, `/api/admin/benchmark?lookups=` | admin |
| POST / PUT / DELETE | `/api/admin/users`, `/api/admin/users/{id}/password`, `/api/admin/users/{id}` | admin |
| GET / POST | `/api/admin/import/sample?students=&invalid=` (download), `/api/admin/import` (upload .xlsx) | admin |

Errors always come back as JSON: `{ "status": 400, "message": "Grade must be between 0 and 100", "details": [] }`.

---

## Sample Excel data

`data/elearning-data-10000.xlsx` – 10,000 students, 100 instructors, 200 courses, 1,000 modules, 4,000 lessons,
600 assignments, 30,000 enrollments (fake data, fixed random seed).
`data/elearning-data-with-errors.xlsx` – 200 students plus deliberately broken rows.

Create other sizes in the admin page, or run `SampleDataGenerator.main` in IntelliJ with arguments
`20000 ../data/my-file.xlsx` (add `--invalid` for broken rows).

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `relation "..." does not exist` | the backend creates tables in schema `elearning`; make sure Flyway ran (check the startup log) |
| `Connection refused` / timeout to Supabase | use the **session pooler** URL, check `sslmode=require`, check the project is not paused |
| `FATAL: too many connections` | lower `DB_POOL_SIZE`; stop backends you are not using |
| Frontend shows "Request failed" everywhere | the backend is not running on port 8080 (or set `BACKEND_URL`) |
| Imported users cannot log in | by design: admin → Users → **Activate** sets a password |
