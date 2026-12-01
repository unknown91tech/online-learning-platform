"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { api, errorText } from "@/lib/api";
import type { Assignment, CourseDetail, Lesson, LessonType, Module, StudentInCourse } from "@/lib/types";
import { formatDate, formatDateTime, fromLocalInput, toLocalInput } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { LessonIcon } from "@/components/LessonIcon";
import { CourseForm } from "@/components/CourseForm";
import { ErrorAlert, PageHead, Spinner, StatusBadge, SuccessAlert } from "@/components/ui";

function ManageCourse() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const [course, setCourse] = useState<CourseDetail | null>(null);
  const [students, setStudents] = useState<StudentInCourse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [tab, setTab] = useState<"content" | "assignments" | "details" | "students">("content");
  const [newModule, setNewModule] = useState("");

  const load = useCallback(async () => {
    try {
      setCourse(await api.get<CourseDetail>(`/courses/${id}`));
      setStudents(await api.get<StudentInCourse[]>(`/instructor/courses/${id}/students`));
    } catch (e) {
      setError(errorText(e));
    }
  }, [id]);

  useEffect(() => {
    load();
  }, [load]);

  /** Runs an API call, shows success or the validation message from Java, then reloads. */
  const run = useCallback(
    async (action: () => Promise<unknown>, success: string) => {
      setError(null);
      try {
        await action();
        setMessage(success);
        await load();
        return true;
      } catch (e) {
        setError(errorText(e));
        setMessage(null);
        return false;
      }
    },
    [load],
  );

  /**
   * "Delete course": the backend deletes it when nobody is enrolled, and archives it otherwise
   * (enrolled students keep their progress and certificates).
   */
  async function deleteOrArchive(c: CourseDetail) {
    const hasStudents = c.enrollmentCount > 0;
    const question = hasStudents
      ? `${c.enrollmentCount === 1 ? "1 student is" : `${c.enrollmentCount} students are`} enrolled, so this course will be archived instead of deleted.\n\nIt disappears from the catalog and takes no new students, but enrolled students keep their lessons, grades and certificates. You can restore it later.\n\nArchive the course?`
      : "Delete this course for good? All modules, lessons and assignments go with it. This can't be undone.";
    if (!confirm(question)) return;
    setError(null);
    try {
      const { outcome } = await api.del<{ outcome: "DELETED" | "ARCHIVED" }>(`/instructor/courses/${c.id}`);
      if (outcome === "DELETED") {
        router.push("/instructor");
        return;
      }
      setMessage("Course archived. It's hidden from the catalog and takes no new students; enrolled students keep their access.");
      await load();
    } catch (e) {
      setError(errorText(e));
      setMessage(null);
    }
  }

  if (!course) return error ? <ErrorAlert error={error} /> : <Spinner />;
  if (course.viewerAccess !== "OWNER") return <div className="alert alert-warning">Only the instructor who teaches this course can edit it.</div>;

  return (
    <>
      <nav className="small mb-3">
        <Link href="/instructor" className="link-quiet">
          ← My teaching
        </Link>
      </nav>
      <PageHead
        eyebrow="Editing course"
        title={course.title}
        intro={`${formatDate(course.startDate)} – ${formatDate(course.endDate)} · ${
          course.enrollmentCount === 1 ? "1 student" : `${course.enrollmentCount} students`
        }`}
      >
        <Link href={`/courses/${course.id}`} className="btn btn-outline-secondary btn-sm">
          See what students see
        </Link>
        <Link href={`/instructor/courses/${course.id}/gradebook`} className="btn btn-primary btn-sm">
          Grade submissions
        </Link>
      </PageHead>
      <ErrorAlert error={error} onClose={() => setError(null)} />
      <SuccessAlert message={message} onClose={() => setMessage(null)} />
      {course.archived && (
        <div className="alert alert-warning d-flex flex-wrap align-items-center justify-content-between gap-2">
          <span>
            <strong>Archived.</strong> This course is hidden from the catalog and takes no new students. Enrolled
            students can still finish it.
          </span>
          <button
            className="btn btn-sm btn-outline-dark"
            onClick={() => run(() => api.put(`/instructor/courses/${id}/restore`), "Course restored to the catalog")}
          >
            Restore to catalog
          </button>
        </div>
      )}

      <ul className="nav nav-tabs mb-3">
        {(["content", "assignments", "details", "students"] as const).map((t) => (
          <li className="nav-item" key={t}>
            <button className={`nav-link ${tab === t ? "active" : ""}`} onClick={() => setTab(t)}>
              {t === "content" ? "Modules and lessons" : t === "details" ? "Course details" : t[0].toUpperCase() + t.slice(1)}
              {t === "students" && ` (${students.length})`}
            </button>
          </li>
        ))}
      </ul>

      {tab === "content" && (
        <>
          {course.modules.map((m) => (
            <ModuleEditor key={m.id} module={m} run={run} />
          ))}
          <form
            className="d-flex gap-2 mt-3"
            onSubmit={async (e) => {
              e.preventDefault();
              if (await run(() => api.post(`/instructor/courses/${id}/modules`, { title: newModule }), "Module added"))
                setNewModule("");
            }}
          >
            <input
              className="form-control"
              placeholder="Name of the next module, e.g. “Getting started”"
              value={newModule}
              onChange={(e) => setNewModule(e.target.value)}
              required
            />
            <button className="btn btn-outline-secondary text-nowrap">Add module</button>
          </form>
        </>
      )}

      {tab === "assignments" && (
        <>
          {course.assignments.map((a) => (
            <AssignmentEditor key={a.id} courseId={course.id} assignment={a} run={run} />
          ))}
          <div className="card border-0 shadow-sm">
            <div className="card-body">
              <h2 className="h6">New assignment</h2>
              <p className="small text-secondary">
                The deadline must be between {formatDate(course.startDate)} and {formatDate(course.endDate)}.
              </p>
              <AssignmentEditor courseId={course.id} run={run} />
            </div>
          </div>
        </>
      )}

      {tab === "details" && (
        <div className="card border-0 shadow-sm">
          <div className="card-body">
            <CourseForm
              initial={{
                title: course.title,
                description: course.description ?? "",
                category: course.category,
                startDate: course.startDate,
                endDate: course.endDate,
                passMarkPercent: course.passMarkPercent,
              }}
              submitLabel="Save changes"
              onSubmit={async (v) => {
                await run(() => api.put(`/instructor/courses/${id}`, v), "Course saved");
              }}
            />
            <hr />
            <button className="btn btn-outline-danger btn-sm" onClick={() => deleteOrArchive(course)}>
              {course.enrollmentCount > 0 ? "Archive course" : "Delete course"}
            </button>
            <span className="small text-secondary ms-2">
              {course.enrollmentCount > 0
                ? "Students are enrolled, so the course is archived instead of deleted. They keep their progress and certificates."
                : "No students yet, so the course is deleted for good."}
            </span>
          </div>
        </div>
      )}

      {tab === "students" && (
        <div className="table-responsive card border-0 shadow-sm">
          <table className="table mb-0">
            <thead>
              <tr>
                <th>Student</th>
                <th>Status</th>
                <th>Enrolled</th>
                <th className="text-end">Lessons done</th>
                <th className="text-end">Submissions</th>
              </tr>
            </thead>
            <tbody>
              {students.map((s) => (
                <tr key={s.studentId}>
                  <td>
                    {s.name}
                    <div className="small text-secondary">{s.email}</div>
                  </td>
                  <td>
                    <StatusBadge status={s.status} />
                  </td>
                  <td className="small">{formatDate(s.enrolledAt)}</td>
                  <td className="text-end">
                    {s.completedLessons}/{course.lessonCount}
                  </td>
                  <td className="text-end">{s.submissions}</td>
                </tr>
              ))}
              {students.length === 0 && (
                <tr>
                  <td colSpan={5} className="text-secondary">
                    No students yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}

type Run = (action: () => Promise<unknown>, success: string) => Promise<boolean>;

function ModuleEditor({ module: m, run }: { module: Module; run: Run }) {
  const [title, setTitle] = useState(m.title);
  const [adding, setAdding] = useState(false);
  return (
    <div className="card border-0 shadow-sm mb-3">
      <div className="card-header bg-white d-flex gap-2 align-items-center">
        <span className="text-secondary">{m.orderIndex}.</span>
        <input className="form-control form-control-sm" value={title} onChange={(e) => setTitle(e.target.value)} />
        <button
          className="btn btn-sm btn-outline-secondary"
          disabled={title === m.title}
          onClick={() => run(() => api.put(`/instructor/modules/${m.id}`, { title }), "Module renamed")}
        >
          Rename
        </button>
        <button
          className="btn btn-sm btn-outline-danger"
          onClick={() =>
            confirm(`Delete module "${m.title}" and its lessons?`) &&
            run(() => api.del(`/instructor/modules/${m.id}`), "Module deleted")
          }
        >
          Delete
        </button>
      </div>
      <ul className="list-group list-group-flush">
        {m.lessons.map((l) => (
          <LessonRow key={l.id} lesson={l} run={run} />
        ))}
      </ul>
      <div className="card-body">
        {adding ? (
          <LessonForm
            onCancel={() => setAdding(false)}
            onSave={async (body) => {
              if (await run(() => api.post(`/instructor/modules/${m.id}/lessons`, body), "Lesson added")) setAdding(false);
            }}
          />
        ) : (
          <button className="btn btn-sm btn-outline-primary" onClick={() => setAdding(true)}>
            Add a lesson
          </button>
        )}
      </div>
    </div>
  );
}

function LessonRow({ lesson: l, run }: { lesson: Lesson; run: Run }) {
  const [editing, setEditing] = useState(false);
  if (editing) {
    return (
      <li className="list-group-item">
        <LessonForm
          initial={l}
          onCancel={() => setEditing(false)}
          onSave={async (body) => {
            if (await run(() => api.put(`/instructor/lessons/${l.id}`, body), "Lesson saved")) setEditing(false);
          }}
        />
      </li>
    );
  }
  return (
    <li className="list-group-item d-flex justify-content-between align-items-center">
      <span className="d-flex align-items-center gap-2">
        <LessonIcon type={l.type} /> {l.title} <span className="small text-secondary num">· {l.durationMin} min</span>
      </span>
      <span className="text-nowrap">
        <button className="btn btn-sm btn-link" onClick={() => setEditing(true)}>
          Edit
        </button>
        <button
          className="btn btn-sm btn-link text-danger"
          onClick={() =>
            confirm(`Delete lesson "${l.title}"?`) && run(() => api.del(`/instructor/lessons/${l.id}`), "Lesson deleted")
          }
        >
          Delete
        </button>
      </span>
    </li>
  );
}

function LessonForm({
  initial,
  onSave,
  onCancel,
}: {
  initial?: Lesson;
  onSave: (body: { type: LessonType; title: string; durationMin: number; content: string }) => Promise<void>;
  onCancel: () => void;
}) {
  const [type, setType] = useState<LessonType>(initial?.type ?? "VIDEO");
  const [title, setTitle] = useState(initial?.title ?? "");
  const [duration, setDuration] = useState(initial?.durationMin ?? 10);
  const [content, setContent] = useState(initial?.content ?? "");
  return (
    <form
      className="row g-2"
      onSubmit={(e) => {
        e.preventDefault();
        onSave({ type, title, durationMin: duration, content });
      }}
    >
      <div className="col-sm-3">
        <select
          className="form-select form-select-sm"
          value={type}
          disabled={!!initial}
          onChange={(e) => setType(e.target.value as LessonType)}
        >
          <option value="VIDEO">Video</option>
          <option value="TEXT">Text</option>
        </select>
      </div>
      <div className="col-sm-6">
        <input
          className="form-control form-control-sm"
          placeholder="Lesson title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
        />
      </div>
      <div className="col-sm-3">
        <div className="input-group input-group-sm">
          <input
            type="number"
            min={1}
            max={600}
            className="form-control"
            value={duration}
            onChange={(e) => setDuration(Number(e.target.value))}
            required
          />
          <span className="input-group-text">min</span>
        </div>
      </div>
      <div className="col-12">
        {type === "VIDEO" ? (
          <input
            className="form-control form-control-sm"
            placeholder="Link to the video: an .mp4 file or a YouTube URL"
            value={content}
            onChange={(e) => setContent(e.target.value)}
            required
          />
        ) : (
          <textarea
            className="form-control form-control-sm"
            rows={4}
            placeholder="Write the lesson here (20 characters or more)"
            value={content}
            onChange={(e) => setContent(e.target.value)}
            required
          />
        )}
      </div>
      <div className="col-12 d-flex gap-2">
        <button className="btn btn-sm btn-primary">Save lesson</button>
        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={onCancel}>
          Cancel
        </button>
      </div>
    </form>
  );
}

function AssignmentEditor({ courseId, assignment, run }: { courseId: number; assignment?: Assignment; run: Run }) {
  const [title, setTitle] = useState(assignment?.title ?? "");
  const [description, setDescription] = useState(assignment?.description ?? "");
  const [deadline, setDeadline] = useState(toLocalInput(assignment?.deadline));
  const [maxPoints, setMaxPoints] = useState(assignment?.maxPoints ?? 100);

  const body = () => ({ title, description, deadline: fromLocalInput(deadline), maxPoints });
  const form = (
    <form
      className="row g-2"
      onSubmit={async (e) => {
        e.preventDefault();
        if (assignment) {
          await run(() => api.put(`/instructor/assignments/${assignment.id}`, body()), "Assignment saved");
        } else if (await run(() => api.post(`/instructor/courses/${courseId}/assignments`, body()), "Assignment added")) {
          setTitle("");
          setDescription("");
          setDeadline("");
        }
      }}
    >
      <div className="col-md-6">
        <input
          className="form-control form-control-sm"
          placeholder="Title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
        />
      </div>
      <div className="col-md-4">
        <input
          type="datetime-local"
          className="form-control form-control-sm"
          value={deadline}
          onChange={(e) => setDeadline(e.target.value)}
          required
        />
      </div>
      <div className="col-md-2">
        <div className="input-group input-group-sm">
          <input
            type="number"
            min={1}
            max={1000}
            className="form-control"
            value={maxPoints}
            onChange={(e) => setMaxPoints(Number(e.target.value))}
            required
          />
          <span className="input-group-text">pts</span>
        </div>
      </div>
      <div className="col-12">
        <textarea
          className="form-control form-control-sm"
          rows={2}
          placeholder="Description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
        />
      </div>
      <div className="col-12 d-flex gap-2">
        <button className="btn btn-sm btn-primary">{assignment ? "Save changes" : "Add assignment"}</button>
        {assignment && (
          <button
            type="button"
            className="btn btn-sm btn-outline-danger"
            onClick={() =>
              confirm(`Delete "${assignment.title}" and all its submissions?`) &&
              run(() => api.del(`/instructor/assignments/${assignment.id}`), "Assignment deleted")
            }
          >
            Delete
          </button>
        )}
      </div>
    </form>
  );

  if (!assignment) return form;
  return (
    <div className="card border-0 shadow-sm mb-3">
      <div className="card-body">
        <div className="small text-secondary mb-2">Current deadline: {formatDateTime(assignment.deadline)}</div>
        {form}
      </div>
    </div>
  );
}

export default function ManageCoursePage() {
  return (
    <RequireRole roles={["INSTRUCTOR"]}>
      <ManageCourse />
    </RequireRole>
  );
}
