"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api, errorText } from "@/lib/api";
import type { CourseProgress } from "@/lib/types";
import { formatDate } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { EmptyState, ErrorAlert, PageHead, ProgressBar, Spinner, StatusBadge } from "@/components/ui";
import { toneFor } from "@/components/CourseCard";

function MyCourses() {
  const [courses, setCourses] = useState<CourseProgress[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<CourseProgress[]>("/student/courses")
      .then(setCourses)
      .catch((e) => setError(errorText(e)));
  }, []);

  if (!courses) return error ? <ErrorAlert error={error} /> : <Spinner />;

  const active = courses.filter((c) => c.status === "ACTIVE").length;

  return (
    <>
      <PageHead
        title="My learning"
        intro={
          courses.length === 0
            ? undefined
            : active === 0
              ? "No courses in progress right now."
              : `You have ${active} ${active === 1 ? "course" : "courses"} on the go.`
        }
      >
        <Link href="/courses" className="btn btn-outline-secondary">
          Find another course
        </Link>
      </PageHead>
      {courses.length === 0 && (
        <EmptyState title="You haven't joined a course yet">
          <p>Have a look through what&apos;s on offer. Joining is free, and you can leave any time.</p>
          <Link href="/courses" className="btn btn-primary">
            Browse courses
          </Link>
        </EmptyState>
      )}
      <div className="row g-3">
        {courses.map((c, i) => (
          <div className="col-md-6 rise" style={{ animationDelay: `${i * 50}ms` }} key={c.courseId}>
            <article className="surface h-100 p-4 d-flex flex-column">
              <div className="d-flex justify-content-between align-items-center mb-2">
                <span className={`badge ${toneFor(c.category)}`}>{c.category}</span>
                <span>
                  {c.archived && <span className="badge text-bg-secondary me-1">No longer offered</span>}
                  <StatusBadge status={c.status} />
                </span>
              </div>
              <h2 className="h4 mb-1">{c.title}</h2>
              <p className="small text-secondary mb-4">
                with {c.instructorName} · {c.endDate < new Date().toISOString().slice(0, 10) ? "ended" : "runs until"} {formatDate(c.endDate)}
              </p>
              <div className="mt-auto">
                <ProgressBar done={c.completedLessons} total={c.totalLessons} label="Lessons finished" />
                <div className="d-flex gap-2 mt-3 align-items-center flex-wrap">
                  <Link href={`/learn/${c.courseId}`} className="btn btn-primary btn-sm">
                    {c.completedLessons === 0
                      ? "Start"
                      : c.completedLessons === c.totalLessons
                        ? "Review lessons"
                        : "Continue"}
                  </Link>
                  <Link href={`/courses/${c.courseId}`} className="btn btn-outline-secondary btn-sm">
                    Course details
                  </Link>
                  {c.certificateCode && (
                    <Link href={`/verify/${c.certificateCode}`} className="ms-auto small fw-semibold">
                      View certificate
                    </Link>
                  )}
                </div>
              </div>
            </article>
          </div>
        ))}
      </div>
    </>
  );
}

export default function MyCoursesPage() {
  return (
    <RequireRole roles={["STUDENT"]}>
      <MyCourses />
    </RequireRole>
  );
}
