"use client";

import { percent } from "@/lib/format";

export function Spinner({ label = "Loading…" }: { label?: string }) {
  return (
    <div className="d-flex align-items-center gap-2 text-secondary my-4" role="status">
      <span className="spinner-soft" />
      <span className="small">{label}</span>
    </div>
  );
}

/** Page title with an optional short line underneath and actions on the right. */
export function PageHead({
  title,
  intro,
  eyebrow,
  children,
}: {
  title: React.ReactNode;
  intro?: React.ReactNode;
  eyebrow?: React.ReactNode;
  children?: React.ReactNode;
}) {
  return (
    <header className="page-head d-flex flex-wrap justify-content-between align-items-end gap-3 rise">
      <div>
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h1>{title}</h1>
        {intro && <p>{intro}</p>}
      </div>
      {children && <div className="d-flex gap-2 flex-wrap">{children}</div>}
    </header>
  );
}

export function EmptyState({ title, children }: { title: string; children?: React.ReactNode }) {
  return (
    <div className="empty-state">
      <h2>{title}</h2>
      {children}
    </div>
  );
}

export function ErrorAlert({ error, onClose }: { error: string | null; onClose?: () => void }) {
  if (!error) return null;
  return (
    <div className="alert alert-danger d-flex justify-content-between align-items-start gap-3" role="alert">
      <span>{error}</span>
      {onClose && <button type="button" className="btn-close btn-sm" aria-label="Dismiss" onClick={onClose} />}
    </div>
  );
}

export function SuccessAlert({ message, onClose }: { message: string | null; onClose?: () => void }) {
  if (!message) return null;
  return (
    <div className="alert alert-success d-flex justify-content-between align-items-start gap-3" role="status">
      <span>{message}</span>
      {onClose && <button type="button" className="btn-close btn-sm" aria-label="Dismiss" onClick={onClose} />}
    </div>
  );
}

export function ProgressBar({ done, total, label }: { done: number; total: number; label?: string }) {
  const p = percent(done, total);
  return (
    <div>
      <div className="d-flex justify-content-between small text-secondary mb-1 progress-meta">
        <span>{label ?? "Progress"}</span>
        <span>
          {done} of {total}
          {p === 100 ? " · done" : ` · ${p}%`}
        </span>
      </div>
      <div className="progress" role="progressbar" aria-valuenow={p} aria-valuemin={0} aria-valuemax={100}>
        <div className={`progress-bar ${p === 100 ? "bg-success" : ""}`} style={{ width: `${p}%` }} />
      </div>
    </div>
  );
}

export function Pagination({
  page,
  size,
  total,
  onPage,
}: {
  page: number;
  size: number;
  total: number;
  onPage: (p: number) => void;
}) {
  const pages = Math.max(1, Math.ceil(total / size));
  if (pages <= 1) return null;
  const from = page * size + 1;
  const to = Math.min(total, (page + 1) * size);
  return (
    <nav className="d-flex flex-wrap align-items-center justify-content-between gap-2 mt-4" aria-label="Pages">
      <span className="small text-secondary num">
        Showing {from.toLocaleString()}–{to.toLocaleString()} of {total.toLocaleString()}
      </span>
      <div className="d-flex align-items-center gap-2">
        <button className="btn btn-outline-secondary btn-sm" disabled={page === 0} onClick={() => onPage(page - 1)}>
          Previous
        </button>
        <span className="small text-secondary num px-1">
          {page + 1} / {pages}
        </span>
        <button
          className="btn btn-outline-secondary btn-sm"
          disabled={page >= pages - 1}
          onClick={() => onPage(page + 1)}
        >
          Next
        </button>
      </div>
    </nav>
  );
}

const STATUS_LABEL: Record<string, { text: string; tone: string }> = {
  ACTIVE: { text: "In progress", tone: "primary" },
  COMPLETED: { text: "Completed", tone: "success" },
  DROPPED: { text: "Left the course", tone: "secondary" },
};

export function StatusBadge({ status }: { status: string }) {
  const s = STATUS_LABEL[status] ?? { text: status.toLowerCase(), tone: "info" };
  return <span className={`badge text-bg-${s.tone}`}>{s.text}</span>;
}
