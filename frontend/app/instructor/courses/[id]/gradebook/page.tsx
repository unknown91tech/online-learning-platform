"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { api, errorText, query } from "@/lib/api";
import type { CourseDetail, GradebookRow } from "@/lib/types";
import { formatDateTime } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { EmptyState, ErrorAlert, PageHead, Spinner, SuccessAlert } from "@/components/ui";

function Gradebook() {
  const { id } = useParams<{ id: string }>();
  const [course, setCourse] = useState<CourseDetail | null>(null);
  const [rows, setRows] = useState<GradebookRow[] | null>(null);
  const [ungradedOnly, setUngradedOnly] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setRows(await api.get<GradebookRow[]>(`/instructor/courses/${id}/gradebook${query({ ungradedOnly })}`));
    } catch (e) {
      setError(errorText(e));
    }
  }, [id, ungradedOnly]);

  useEffect(() => {
    api.get<CourseDetail>(`/courses/${id}`).then(setCourse).catch(() => undefined);
  }, [id]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <>
      <nav className="small mb-3">
        <Link href={`/instructor/courses/${id}`} className="link-quiet">
          ← {course?.title ?? "Course"}
        </Link>
      </nav>
      <PageHead
        title="Grading"
        intro="Submissions that still need a grade are listed first. Grades must be between 0 and the assignment's maximum."
      >
        <div className="form-check form-switch mb-0 align-self-center">
          <input
            className="form-check-input"
            type="checkbox"
            id="ungraded"
            checked={ungradedOnly}
            onChange={(e) => setUngradedOnly(e.target.checked)}
          />
          <label className="form-check-label" htmlFor="ungraded">
            Only show ungraded work
          </label>
        </div>
      </PageHead>
      <ErrorAlert error={error} onClose={() => setError(null)} />
      <SuccessAlert message={message} onClose={() => setMessage(null)} />
      {!rows ? (
        <Spinner />
      ) : rows.length === 0 ? (
        <EmptyState title={ungradedOnly ? "You're all caught up" : "Nothing handed in yet"}>
          <p className="mb-0">
            {ungradedOnly
              ? "Every submission in this course has a grade."
              : "Submissions show up here as soon as students hand in their work."}
          </p>
        </EmptyState>
      ) : (
        rows.map((r) => (
          <GradeRow
            key={r.submissionId}
            row={r}
            onGraded={async (msg) => {
              setMessage(msg);
              setError(null);
              await load();
            }}
            onError={setError}
          />
        ))
      )}
    </>
  );
}

function GradeRow({
  row: r,
  onGraded,
  onError,
}: {
  row: GradebookRow;
  onGraded: (msg: string) => Promise<void>;
  onError: (msg: string) => void;
}) {
  const [points, setPoints] = useState<string>(r.grade === null ? "" : String(r.grade));
  const [feedback, setFeedback] = useState(r.feedback ?? "");
  const [busy, setBusy] = useState(false);

  async function save(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      await api.put(`/instructor/submissions/${r.submissionId}/grade`, { points: Number(points), feedback });
      await onGraded(`Graded ${r.studentName}: ${points}/${r.maxPoints}`);
    } catch (err) {
      onError(errorText(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="card border-0 shadow-sm mb-3">
      <div className="card-body">
        <div className="d-flex justify-content-between flex-wrap gap-2">
          <div>
            <strong>{r.studentName}</strong> <span className="small text-secondary">{r.studentEmail}</span>
            <div className="small text-secondary">{r.assignmentTitle}</div>
          </div>
          <div className="small text-end">
            submitted {formatDateTime(r.submittedAt)}{" "}
            {r.late ? (
              <span className="badge text-bg-danger">late</span>
            ) : (
              <span className="badge text-bg-success">on time</span>
            )}
            <div className="text-secondary">deadline {formatDateTime(r.deadline)}</div>
          </div>
        </div>
        <pre className="bg-light p-2 rounded small mt-2 mb-2" style={{ whiteSpace: "pre-wrap" }}>
          {r.content}
        </pre>
        <form className="row g-2 align-items-center" onSubmit={save}>
          <div className="col-auto">
            <div className="input-group input-group-sm" style={{ width: 150 }}>
              <input
                type="number"
                className="form-control"
                value={points}
                onChange={(e) => setPoints(e.target.value)}
                required
              />
              <span className="input-group-text">/ {r.maxPoints}</span>
            </div>
          </div>
          <div className="col">
            <input
              className="form-control form-control-sm"
              placeholder="A sentence or two for the student (optional)"
              value={feedback}
              onChange={(e) => setFeedback(e.target.value)}
            />
          </div>
          <div className="col-auto">
            <button className="btn btn-sm btn-primary" disabled={busy}>
              {r.grade === null ? "Save grade" : "Update grade"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default function GradebookPage() {
  return (
    <RequireRole roles={["INSTRUCTOR"]}>
      <Gradebook />
    </RequireRole>
  );
}
