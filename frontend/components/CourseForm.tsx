"use client";

import { useState } from "react";

export interface CourseFormValues {
  title: string;
  description: string;
  category: string;
  startDate: string;
  endDate: string;
  passMarkPercent: number;
}

export const EMPTY_COURSE: CourseFormValues = {
  title: "",
  description: "",
  category: "",
  startDate: "",
  endDate: "",
  passMarkPercent: 50,
};

/** Create/edit form for a course. Date-range validation happens again in Java. */
export function CourseForm({
  initial,
  submitLabel,
  onSubmit,
}: {
  initial: CourseFormValues;
  submitLabel: string;
  onSubmit: (values: CourseFormValues) => Promise<void>;
}) {
  const [v, setV] = useState(initial);
  const [busy, setBusy] = useState(false);
  const set = (key: keyof CourseFormValues) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
    setV({ ...v, [key]: key === "passMarkPercent" ? Number(e.target.value) : e.target.value });
  const datesInvalid = v.startDate && v.endDate && v.endDate < v.startDate;

  return (
    <form
      className="row g-3"
      onSubmit={async (e) => {
        e.preventDefault();
        setBusy(true);
        try {
          await onSubmit(v);
        } finally {
          setBusy(false);
        }
      }}
    >
      <div className="col-md-8">
        <label className="form-label">Title</label>
        <input className="form-control" value={v.title} onChange={set("title")} required maxLength={200} />
      </div>
      <div className="col-md-4">
        <label className="form-label">Category</label>
        <input className="form-control" value={v.category} onChange={set("category")} required maxLength={80} />
      </div>
      <div className="col-12">
        <label className="form-label">Description</label>
        <textarea className="form-control" rows={3} value={v.description} onChange={set("description")} />
      </div>
      <div className="col-sm-4">
        <label className="form-label">Start date</label>
        <input type="date" className="form-control" value={v.startDate} onChange={set("startDate")} required />
      </div>
      <div className="col-sm-4">
        <label className="form-label">End date</label>
        <input
          type="date"
          className={`form-control ${datesInvalid ? "is-invalid" : ""}`}
          value={v.endDate}
          onChange={set("endDate")}
          required
        />
        <div className="invalid-feedback">End date must not be before the start date.</div>
      </div>
      <div className="col-sm-4">
        <label className="form-label">Pass mark (%)</label>
        <input
          type="number"
          min={1}
          max={100}
          className="form-control"
          value={v.passMarkPercent}
          onChange={set("passMarkPercent")}
          required
        />
      </div>
      <div className="col-12">
        <button className="btn btn-primary" disabled={busy || !!datesInvalid}>
          {busy ? "Saving…" : submitLabel}
        </button>
      </div>
    </form>
  );
}
