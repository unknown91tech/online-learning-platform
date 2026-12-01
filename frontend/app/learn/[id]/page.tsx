"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { api, errorText } from "@/lib/api";
import type { Assignment, CourseDetail, Lesson, ProgressResult, Submission } from "@/lib/types";
import { formatDateTime } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { LessonContent } from "@/components/LessonContent";
import { LessonQuiz } from "@/components/LessonQuiz";
import { EmptyState, ErrorAlert, ProgressBar, Spinner } from "@/components/ui";
import { LessonIcon } from "@/components/LessonIcon";

function LearnView() {
  const { id } = useParams<{ id: string }>();
  const [course, setCourse] = useState<CourseDetail | null>(null);
  const [selected, setSelected] = useState<number | "assignments" | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [celebrate, setCelebrate] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const c = await api.get<CourseDetail>(`/courses/${id}`);
      setCourse(c);
      return c;
    } catch (e) {
      setError(errorText(e));
      return null;
    }
  }, [id]);

  useEffect(() => {
    load().then((c) => {
      if (!c) return;
      const lessons = c.modules.flatMap((m) => m.lessons);
      const firstOpen = lessons.find((l) => !l.completed) ?? lessons[0];
      setSelected(firstOpen ? firstOpen.id : "assignments");
    });
  }, [load]);

  const lessons = useMemo(() => course?.modules.flatMap((m) => m.lessons) ?? [], [course]);
  const current: Lesson | undefined = lessons.find((l) => l.id === selected);
  const currentIndex = current ? lessons.indexOf(current) : -1;

  async function complete(lesson: Lesson) {
    setBusy(true);
    setError(null);
    try {
      const result = await api.post<ProgressResult>(`/student/lessons/${lesson.id}/complete`);
      if (result.certificateIssuedNow && result.certificate) {
        setCelebrate(result.certificate.verificationCode);
      }
      await load();
      const next = lessons[currentIndex + 1];
      if (next) setSelected(next.id);
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  }

  if (!course) return error ? <ErrorAlert error={error} /> : <Spinner />;
  if (course.viewerAccess !== "ENROLLED") {
    return (
      <EmptyState title="You're not enrolled in this course">
        <p>Join the course first, and the lessons will open up here.</p>
        <Link href={`/courses/${course.id}`} className="btn btn-primary">
          Go to the course page
        </Link>
      </EmptyState>
    );
  }

  return (
    <>
      <nav className="small mb-3">
        <Link href={`/courses/${course.id}`} className="link-quiet">
          ← {course.title}
        </Link>
      </nav>
      {celebrate && (
        <div className="alert alert-success">
          <strong>You&apos;ve finished the course, well done.</strong> Your certificate is ready:{" "}
          <Link href={`/verify/${celebrate}`}>{celebrate}</Link>
        </div>
      )}
      <ErrorAlert error={error} onClose={() => setError(null)} />
      <div className="row g-4">
        <aside className="col-lg-4">
          {course.progress && (
            <div className="surface p-3 mb-4">
                <ProgressBar
                  done={course.progress.completedLessons}
                  total={course.progress.totalLessons}
                  label="Lessons finished"
                />
                <div className="mt-3">
                  <ProgressBar
                    done={course.progress.passedAssignments}
                    total={course.progress.totalAssignments}
                    label="Assignments passed"
                  />
                </div>
                {course.certificateCode && !celebrate && (
                  <div className="small mt-3">
                    Certificate earned · <Link href={`/verify/${course.certificateCode}`}>view it</Link>
                  </div>
                )}
            </div>
          )}
          {course.modules.map((m) => (
            <div key={m.id} className="mb-3">
              <div className="small fw-semibold text-secondary mb-2 d-flex gap-2 align-items-baseline">
                <span className="outline-num">{m.orderIndex}</span>
                {m.title}
              </div>
              <div className="list-group lesson-list">
                {m.lessons.map((l) => (
                  <button
                    key={l.id}
                    className={`list-group-item list-group-item-action d-flex align-items-center gap-2 ${
                      selected === l.id ? "active" : ""
                    }`}
                    onClick={() => setSelected(l.id)}
                  >
                    <LessonIcon type={l.type} done={!!l.completed} />
                    <span className="flex-grow-1 text-start">{l.title}</span>
                    <span className="small text-secondary num">{l.durationMin} min</span>
                  </button>
                ))}
              </div>
            </div>
          ))}
          <button
            className={`btn w-100 ${selected === "assignments" ? "btn-primary" : "btn-outline-secondary"}`}
            onClick={() => setSelected("assignments")}
          >
            {course.assignments.length === 1 ? "1 assignment" : `${course.assignments.length} assignments`}
          </button>
        </aside>

        <section className="col-lg-8">
          {selected === "assignments" ? (
            <Assignments assignments={course.assignments} onChanged={load} />
          ) : current ? (
            <article className="surface p-4 p-md-5 rise" key={current.id}>
                <span className="eyebrow">
                  Lesson {currentIndex + 1} of {lessons.length} · {current.type === "VIDEO" ? "video" : "reading"},{" "}
                  about {current.durationMin} min
                </span>
                <h1 className="h2 mb-4">{current.title}</h1>
                <LessonContent lesson={current} />
                <div className="d-flex justify-content-between align-items-center mt-5 pt-3 border-top">
                  <button
                    className="btn btn-outline-secondary btn-sm"
                    disabled={currentIndex <= 0}
                    onClick={() => setSelected(lessons[currentIndex - 1].id)}
                  >
                    Previous
                  </button>
                  {current.completed ? (
                    <span className="text-success fw-semibold small d-flex align-items-center gap-1">
                      <LessonIcon type={current.type} done /> Done
                    </span>
                  ) : (
                    <button className="btn btn-primary" disabled={busy} onClick={() => complete(current)}>
                      {busy ? "Saving…" : "I've finished this lesson"}
                    </button>
                  )}
                  <button
                    className="btn btn-outline-secondary btn-sm"
                    disabled={currentIndex >= lessons.length - 1}
                    onClick={() => setSelected(lessons[currentIndex + 1].id)}
                  >
                    Next
                  </button>
                </div>
                <LessonQuiz key={current.id} lesson={current} />
            </article>
          ) : (
            <EmptyState title="No lessons yet">
              <p className="mb-0">The instructor hasn&apos;t added any lessons to this course so far.</p>
            </EmptyState>
          )}
        </section>
      </div>
    </>
  );
}

function Assignments({ assignments, onChanged }: { assignments: Assignment[]; onChanged: () => void }) {
  if (assignments.length === 0) return <p className="text-secondary">This course has no assignments.</p>;
  return (
    <>
      {assignments.map((a) => (
        <AssignmentCard key={a.id} assignment={a} onChanged={onChanged} />
      ))}
    </>
  );
}

function AssignmentCard({ assignment: a, onChanged }: { assignment: Assignment; onChanged: () => void }) {
  const [content, setContent] = useState(a.mySubmission?.content ?? "");
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState<Submission | null>(null);
  const [busy, setBusy] = useState(false);
  const graded = a.mySubmission?.grade !== null && a.mySubmission?.grade !== undefined;

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      setSaved(await api.post<Submission>(`/student/assignments/${a.id}/submission`, { content }));
      onChanged();
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <article className="surface p-4 mb-3">
        <div className="d-flex justify-content-between flex-wrap gap-2">
          <h2 className="h4 mb-1">{a.title}</h2>
          <span className={`small num ${a.deadlinePassed ? "text-danger" : "text-secondary"}`}>
            {a.deadlinePassed ? "Was due" : "Due"} {formatDateTime(a.deadline)}
          </span>
        </div>
        <p className="small text-secondary">
          Out of {a.maxPoints} points. You need {a.passPoints} to pass.
        </p>
        {a.description && <p>{a.description}</p>}

        {a.mySubmission && (
          <div className="small mb-2">
            <span className="text-secondary">Handed in {formatDateTime(a.mySubmission.submittedAt)}</span>{" "}
            {a.mySubmission.late && <span className="badge text-bg-secondary">late</span>}{" "}
            {graded ? (
              <span className={`badge text-bg-${a.mySubmission.passed ? "success" : "danger"}`}>
                {a.mySubmission.grade} / {a.maxPoints} · {a.mySubmission.passed ? "passed" : "not passed"}
              </span>
            ) : (
              <span className="badge text-bg-warning">Not graded yet</span>
            )}
            {a.mySubmission.feedback && (
              <blockquote className="feedback mt-3 mb-0">
                <span className="d-block small text-secondary mb-1">Your instructor wrote:</span>
                {a.mySubmission.feedback}
              </blockquote>
            )}
          </div>
        )}

        <ErrorAlert error={error} />
        {saved && !error && (
          <div className="alert alert-success py-2 small">
            Handed in.{saved.late ? " It came in after the deadline, so it's marked as late." : " Your instructor will grade it soon."}
          </div>
        )}
        {!graded && (
          <form onSubmit={submit}>
            {a.deadlinePassed && !a.mySubmission && (
              <div className="alert alert-warning py-2 small">
                The deadline has passed. You can still hand this in, but it will be marked as late.
              </div>
            )}
            <textarea
              className="form-control mb-2"
              rows={4}
              placeholder="Write your answer here, or paste a link to your work"
              value={content}
              onChange={(e) => setContent(e.target.value)}
              required
            />
            <button className="btn btn-primary btn-sm" disabled={busy}>
              {busy ? "Handing in…" : a.mySubmission ? "Update my answer" : "Hand in"}
            </button>
          </form>
        )}
    </article>
  );
}

export default function LearnPage() {
  return (
    <RequireRole roles={["STUDENT"]}>
      <LearnView />
    </RequireRole>
  );
}
