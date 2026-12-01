"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { api, errorText } from "@/lib/api";
import type { CourseDetail } from "@/lib/types";
import { formatDate, formatDateTime } from "@/lib/format";
import { useAuth } from "@/components/AuthProvider";
import { ErrorAlert, ProgressBar, Spinner, StatusBadge, SuccessAlert } from "@/components/ui";
import { LessonIcon } from "@/components/LessonIcon";
import { toneFor } from "@/components/CourseCard";

export default function CoursePage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const router = useRouter();
  const [course, setCourse] = useState<CourseDetail | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    api
      .get<CourseDetail>(`/courses/${id}`)
      .then(setCourse)
      .catch((e) => setError(errorText(e)));
  }, [id]);

  useEffect(() => {
    load();
  }, [load, user]);

  async function enroll() {
    if (!user) {
      router.push(`/login?next=/courses/${id}`);
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await api.post(`/student/courses/${id}/enroll`);
      setMessage("You're in. The first lesson is waiting for you.");
      load();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  }

  async function drop() {
    const question = course?.archived
      ? "Leave this course? It is no longer offered, so you won't be able to join it again."
      : "Leave this course? Your progress is kept, so you can pick it up again later.";
    if (!confirm(question)) return;
    try {
      await api.del(`/student/courses/${id}/enroll`);
      setMessage("You've left the course. Your progress is still saved.");
      load();
    } catch (e) {
      setError(errorText(e));
    }
  }

  if (!course) return error ? <ErrorAlert error={error} /> : <Spinner />;

  const enrolled = course.viewerAccess === "ENROLLED";
  const canEnroll = !enrolled && course.viewerAccess !== "OWNER" && (!user || user.role === "STUDENT");

  return (
    <>
      <nav className="small mb-3">
        <Link href="/courses" className="link-quiet">
          ← All courses
        </Link>
      </nav>
      <div className="row g-4 g-lg-5">
        <div className="col-lg-8 rise">
          <span className={`badge mb-3 ${toneFor(course.category)}`}>{course.category}</span>
          <h1 className="display-5 mb-3">{course.title}</h1>
          <p className="lead mb-4">{course.description}</p>
          <dl className="course-facts">
            <div>
              <dt>Taught by</dt>
              <dd>{course.instructorName}</dd>
            </div>
            <div>
              <dt>Runs</dt>
              <dd className="num">
                {formatDate(course.startDate)} – {formatDate(course.endDate)}
              </dd>
            </div>
            <div>
              <dt>Lessons</dt>
              <dd className="num">{course.lessonCount}</dd>
            </div>
            <div>
              <dt>To pass</dt>
              <dd className="num">{course.passMarkPercent}% per assignment</dd>
            </div>
          </dl>
          <ErrorAlert error={error} onClose={() => setError(null)} />
          <SuccessAlert message={message} onClose={() => setMessage(null)} />

          <h2 className="h3 mt-5 mb-3">What you&apos;ll go through</h2>
          {course.modules.length === 0 && <p className="text-secondary">The instructor hasn&apos;t added any modules yet.</p>}
          <div className="outline">
            {course.modules.map((m) => (
              <section className="outline-module" key={m.id}>
                <h3>
                  <span className="outline-num">{m.orderIndex}</span>
                  {m.title}
                </h3>
                <ul>
                  {m.lessons.map((l) => (
                    <li key={l.id} className={l.completed ? "done" : ""}>
                      <LessonIcon type={l.type} done={!!l.completed} />
                      <span className="flex-grow-1">{l.title}</span>
                      <span className="small text-secondary num">{l.durationMin} min</span>
                    </li>
                  ))}
                  {m.lessons.length === 0 && <li className="text-secondary small">No lessons in this module yet.</li>}
                </ul>
              </section>
            ))}
          </div>

          <h2 className="h3 mt-5 mb-3">Assignments</h2>
          {course.assignments.length === 0 && <p className="text-secondary">This course has no assignments.</p>}
          <ul className="list-group">
            {course.assignments.map((a) => (
              <li className="list-group-item py-3" key={a.id}>
                <div className="d-flex flex-wrap justify-content-between gap-2">
                  <strong>{a.title}</strong>
                  <span className="small text-secondary num">
                    Due {formatDateTime(a.deadline)} · {a.maxPoints} points
                  </span>
                </div>
                {a.mySubmission && (
                  <div className="small mt-2 d-flex gap-1 flex-wrap">
                    {a.mySubmission.grade === null ? (
                      <span className="badge text-bg-warning">Handed in, not graded yet</span>
                    ) : (
                      <span className={`badge text-bg-${a.mySubmission.passed ? "success" : "danger"}`}>
                        {a.mySubmission.grade} / {a.maxPoints} · {a.mySubmission.passed ? "passed" : "not passed"}
                      </span>
                    )}
                    {a.mySubmission.late && <span className="badge text-bg-secondary">Handed in late</span>}
                  </div>
                )}
              </li>
            ))}
          </ul>
        </div>

        <div className="col-lg-4">
          <div className="surface p-4 sticky-lg-top rise" style={{ top: "5.5rem", animationDelay: "100ms" }}>
            {enrolled && course.progress ? (
              <>
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <span className="fw-semibold">Your progress</span>
                  <StatusBadge status={course.enrollmentStatus ?? "ACTIVE"} />
                </div>
                <ProgressBar
                  done={course.progress.completedLessons}
                  total={course.progress.totalLessons}
                  label="Lessons"
                />
                <div className="mt-3">
                  <ProgressBar
                    done={course.progress.passedAssignments}
                    total={course.progress.totalAssignments}
                    label="Assignments passed"
                  />
                </div>
                {course.archived && (
                  <div className="alert alert-secondary small mt-3 mb-0">
                    This course is no longer offered to new students. You can still finish it.
                  </div>
                )}
                {course.certificateCode && (
                  <div className="alert alert-success small mt-3 mb-0">
                    You&apos;ve earned the certificate.{" "}
                    <Link href={`/verify/${course.certificateCode}`}>View it</Link>
                  </div>
                )}
                <Link href={`/learn/${course.id}`} className="btn btn-primary w-100 mt-4">
                  {course.progress.completedLessons === 0 ? "Start the first lesson" : "Continue learning"}
                </Link>
                {course.enrollmentStatus === "ACTIVE" && (
                  <button className="btn-text small w-100 mt-2" onClick={drop}>
                    Leave this course
                  </button>
                )}
              </>
            ) : course.viewerAccess === "OWNER" ? (
              <>
                <p className="fw-semibold mb-1">This is your course</p>
                <p className="small text-secondary">
                  {course.enrollmentCount === 1 ? "1 student is" : `${course.enrollmentCount} students are`} enrolled.
                </p>
                {user?.role === "INSTRUCTOR" && (
                  <>
                    <Link href={`/instructor/courses/${course.id}`} className="btn btn-primary w-100">
                      Edit the course
                    </Link>
                    <Link
                      href={`/instructor/courses/${course.id}/gradebook`}
                      className="btn btn-outline-secondary w-100 mt-2"
                    >
                      Grade submissions
                    </Link>
                  </>
                )}
              </>
            ) : course.archived ? (
              <>
                <p className="fw-semibold mb-1">No longer offered</p>
                <p className="small text-secondary mb-0">The instructor has archived this course, so it takes no new students.</p>
              </>
            ) : course.ended ? (
              <>
                <p className="fw-semibold mb-1">This course has finished</p>
                <p className="small text-secondary mb-0">
                  It ended on {formatDate(course.endDate)}, so it&apos;s no longer open for new students.
                </p>
              </>
            ) : canEnroll ? (
              <>
                <p className="fw-semibold mb-1">Free to join</p>
                <p className="small text-secondary">
                  Work at your own pace until {formatDate(course.endDate)}.{" "}
                  {course.enrollmentCount > 0 &&
                    `${course.enrollmentCount.toLocaleString()} ${course.enrollmentCount === 1 ? "person has" : "people have"} already joined.`}
                </p>
                <button className="btn btn-primary w-100" onClick={enroll} disabled={busy}>
                  {user ? (busy ? "Enrolling…" : "Enrol in this course") : "Log in to enrol"}
                </button>
              </>
            ) : (
              <p className="small text-secondary mb-0">Only student accounts can enrol in courses.</p>
            )}
          </div>
        </div>
      </div>
    </>
  );
}
