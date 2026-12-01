"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { api, errorText } from "@/lib/api";
import type { CourseStats } from "@/lib/types";
import { formatDate } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { CourseForm, EMPTY_COURSE } from "@/components/CourseForm";
import { EmptyState, ErrorAlert, PageHead, Spinner } from "@/components/ui";

function InstructorDashboard() {
  const router = useRouter();
  const [courses, setCourses] = useState<CourseStats[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);

  useEffect(() => {
    api
      .get<CourseStats[]>("/instructor/courses")
      .then(setCourses)
      .catch((e) => setError(errorText(e)));
  }, []);

  return (
    <>
      <PageHead
        title="My teaching"
        intro={
          courses && courses.some((c) => c.ungraded > 0)
            ? (() => {
                const n = courses.reduce((sum, c) => sum + c.ungraded, 0);
                return n === 1 ? "1 submission is waiting for a grade." : `${n} submissions are waiting for a grade.`;
              })()
            : "Your courses, how your students are doing, and anything that needs grading."
        }
      >
        <button className={`btn ${showForm ? "btn-outline-secondary" : "btn-primary"}`} onClick={() => setShowForm(!showForm)}>
          {showForm ? "Cancel" : "Start a new course"}
        </button>
      </PageHead>
      <ErrorAlert error={error} onClose={() => setError(null)} />
      {showForm && (
        <div className="card border-0 shadow-sm mb-4 rise">
          <div className="card-body p-4">
            <h2 className="h4 mb-3">New course</h2>
            <CourseForm
              initial={EMPTY_COURSE}
              submitLabel="Create course"
              onSubmit={async (v) => {
                try {
                  const { id } = await api.post<{ id: number }>("/instructor/courses", v);
                  router.push(`/instructor/courses/${id}`);
                } catch (e) {
                  setError(errorText(e));
                }
              }}
            />
          </div>
        </div>
      )}
      {!courses ? (
        <Spinner />
      ) : courses.length === 0 ? (
        <EmptyState title="You're not teaching anything yet">
          <p className="mb-0">Start a new course above. You can add modules, lessons and assignments afterwards.</p>
        </EmptyState>
      ) : (
        <div className="table-responsive surface px-2">
          <table className="table mb-0">
            <thead>
              <tr>
                <th>Course</th>
                <th>Dates</th>
                <th className="text-end">Students</th>
                <th className="text-end">Finished</th>
                <th className="text-end">Average grade</th>
                <th className="text-end">To grade</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {courses.map((c) => (
                <tr key={c.id}>
                  <td>
                    <Link href={`/instructor/courses/${c.id}`} className="fw-semibold text-decoration-none link-quiet">
                      {c.title}
                    </Link>
                    {c.archived && <span className="badge text-bg-secondary ms-2">Archived</span>}
                    <div className="small text-secondary">{c.category}</div>
                  </td>
                  <td className="small">
                    {formatDate(c.startDate)} – {formatDate(c.endDate)}
                  </td>
                  <td className="text-end">{c.students}</td>
                  <td className="text-end">{c.completed}</td>
                  <td className="text-end">{c.averageScorePercent === null ? "–" : `${c.averageScorePercent}%`}</td>
                  <td className="text-end">
                    {c.ungraded > 0 ? <span className="badge text-bg-warning">{c.ungraded}</span> : <span className="text-secondary">–</span>}
                  </td>
                  <td className="text-end text-nowrap">
                    <Link href={`/instructor/courses/${c.id}`} className="btn btn-outline-secondary btn-sm me-1">
                      Edit
                    </Link>
                    <Link href={`/instructor/courses/${c.id}/gradebook`} className={`btn btn-sm ${c.ungraded > 0 ? "btn-primary" : "btn-outline-secondary"}`}>
                      Grade
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}

export default function InstructorPage() {
  return (
    <RequireRole roles={["INSTRUCTOR"]}>
      <InstructorDashboard />
    </RequireRole>
  );
}
