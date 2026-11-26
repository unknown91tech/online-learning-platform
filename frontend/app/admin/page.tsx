"use client";

import { useCallback, useEffect, useState } from "react";
import { api, errorText, query } from "@/lib/api";
import type { BenchmarkReport, ImportReport, Page, Role, UserRow } from "@/lib/types";
import { formatDate } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { ErrorAlert, PageHead, Pagination, Spinner, SuccessAlert } from "@/components/ui";

type Tab = "overview" | "users" | "import" | "benchmark";

function AdminDashboard() {
  const [tab, setTab] = useState<Tab>("overview");
  return (
    <>
      <PageHead title="Admin" intro="Accounts, bulk imports from Excel, and how fast the search and sort algorithms run." />
      <ul className="nav nav-tabs mb-4">
        {(
          [
            ["overview", "Overview"],
            ["users", "Users"],
            ["import", "Import from Excel"],
            ["benchmark", "Performance"],
          ] as [Tab, string][]
        ).map(([key, label]) => (
          <li className="nav-item" key={key}>
            <button className={`nav-link ${tab === key ? "active" : ""}`} onClick={() => setTab(key)}>
              {label}
            </button>
          </li>
        ))}
      </ul>
      {tab === "overview" && <Overview />}
      {tab === "users" && <Users />}
      {tab === "import" && <ImportTab />}
      {tab === "benchmark" && <Benchmark />}
    </>
  );
}

// ---------------------------------------------------------------- overview

function Overview() {
  const [stats, setStats] = useState<Record<string, number> | null>(null);
  const [error, setError] = useState<string | null>(null);
  useEffect(() => {
    api
      .get<Record<string, number>>("/admin/stats")
      .then(setStats)
      .catch((e) => setError(errorText(e)));
  }, []);
  if (!stats) return error ? <ErrorAlert error={error} /> : <Spinner />;
  return (
    <div className="row g-3">
      {Object.entries(stats).map(([key, value]) => (
        <div className="col-6 col-md-4 col-lg-3" key={key}>
          <div className="card border-0 shadow-sm stat-card">
            <div className="card-body">
              <div className="small text-secondary text-capitalize">{key}</div>
              <div className="display-6">{value.toLocaleString()}</div>
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}

// ---------------------------------------------------------------- users

const PAGE_SIZE = 20;

function Users() {
  const [search, setSearch] = useState("");
  const [debounced, setDebounced] = useState("");
  const [role, setRole] = useState("");
  const [sort, setSort] = useState("name");
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<Page<UserRow> | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [showCreate, setShowCreate] = useState(false);

  useEffect(() => {
    const t = setTimeout(() => setDebounced(search), 300);
    return () => clearTimeout(t);
  }, [search]);
  useEffect(() => setPage(0), [debounced, role, sort]);

  const load = useCallback(() => {
    api
      .get<Page<UserRow>>(`/admin/users${query({ search: debounced, role, sort, page, size: PAGE_SIZE })}`)
      .then(setResult)
      .catch((e) => setError(errorText(e)));
  }, [debounced, role, sort, page]);
  useEffect(load, [load]);

  async function activate(u: UserRow) {
    const password = prompt(`New password for ${u.email} (min. 8 characters):`);
    if (!password) return;
    try {
      await api.put(`/admin/users/${u.id}/password`, { password });
      setMessage(`Password set for ${u.email}`);
      load();
    } catch (e) {
      setError(errorText(e));
    }
  }

  async function remove(u: UserRow) {
    if (!confirm(`Delete ${u.firstName} ${u.lastName}? Their enrolments and submissions will be deleted too. This can't be undone.`)) return;
    try {
      await api.del(`/admin/users/${u.id}`);
      setMessage(`Deleted ${u.email}`);
      load();
    } catch (e) {
      setError(errorText(e));
    }
  }

  return (
    <>
      <ErrorAlert error={error} onClose={() => setError(null)} />
      <SuccessAlert message={message} onClose={() => setMessage(null)} />
      <div className="row g-2 mb-3">
        <div className="col-md-5">
          <input
            className="form-control"
            placeholder="Search by name or email"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <div className="col-6 col-md-2">
          <select className="form-select" value={role} onChange={(e) => setRole(e.target.value)}>
            <option value="">All roles</option>
            <option value="STUDENT">Students</option>
            <option value="INSTRUCTOR">Instructors</option>
            <option value="ADMIN">Admins</option>
          </select>
        </div>
        <div className="col-6 col-md-3">
          <select className="form-select" value={sort} onChange={(e) => setSort(e.target.value)}>
            <option value="name">Sort: last name</option>
            <option value="email">Sort: email</option>
            <option value="newest">Sort: newest</option>
            <option value="enrollments">Sort: most enrollments</option>
          </select>
        </div>
        <div className="col-md-2 d-grid">
          <button className="btn btn-primary" onClick={() => setShowCreate(!showCreate)}>
            {showCreate ? "Cancel" : "Add a user"}
          </button>
        </div>
      </div>
      {showCreate && (
        <CreateUser
          onCreated={(email) => {
            setShowCreate(false);
            setMessage(`Created ${email}`);
            load();
          }}
          onError={setError}
        />
      )}
      {!result ? (
        <Spinner />
      ) : (
        <>
          <div className="table-responsive card border-0 shadow-sm">
            <table className="table table-sm mb-0">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th className="text-end">Enrollments</th>
                  <th>Created</th>
                  <th>Login</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {result.items.map((u) => (
                  <tr key={u.id}>
                    <td>
                      {u.lastName}, {u.firstName}
                    </td>
                    <td className="small">{u.email}</td>
                    <td>
                      <span className="badge text-bg-light border">{u.role.toLowerCase()}</span>
                    </td>
                    <td className="text-end">{u.enrollments}</td>
                    <td className="small">{formatDate(u.createdAt)}</td>
                    <td className="small">
                      {u.activated ? "active" : <span className="text-secondary">not activated</span>}
                    </td>
                    <td className="text-end text-nowrap">
                      <button className="btn btn-link btn-sm" onClick={() => activate(u)}>
                        {u.activated ? "Reset password" : "Activate"}
                      </button>
                      <button className="btn btn-link btn-sm text-danger" onClick={() => remove(u)}>
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={page} size={PAGE_SIZE} total={result.total} onPage={setPage} />
        </>
      )}
    </>
  );
}

function CreateUser({ onCreated, onError }: { onCreated: (email: string) => void; onError: (e: string) => void }) {
  const [form, setForm] = useState({
    role: "INSTRUCTOR" as Role,
    firstName: "",
    lastName: "",
    email: "",
    password: "",
    department: "",
  });
  const set = (k: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) =>
    setForm({ ...form, [k]: e.target.value });
  return (
    <form
      className="card border-0 shadow-sm mb-3"
      onSubmit={async (e) => {
        e.preventDefault();
        try {
          await api.post("/admin/users", { ...form, department: form.department || null });
          onCreated(form.email);
        } catch (err) {
          onError(errorText(err));
        }
      }}
    >
      <div className="card-body row g-2">
        <div className="col-md-2">
          <select className="form-select" value={form.role} onChange={set("role")}>
            <option value="STUDENT">Student</option>
            <option value="INSTRUCTOR">Instructor</option>
            <option value="ADMIN">Admin</option>
          </select>
        </div>
        <div className="col-md-2">
          <input className="form-control" placeholder="First name" value={form.firstName} onChange={set("firstName")} required />
        </div>
        <div className="col-md-2">
          <input className="form-control" placeholder="Last name" value={form.lastName} onChange={set("lastName")} required />
        </div>
        <div className="col-md-3">
          <input type="email" className="form-control" placeholder="Email" value={form.email} onChange={set("email")} required />
        </div>
        <div className="col-md-3">
          <input
            type="password"
            className="form-control"
            placeholder="Password (min. 8)"
            value={form.password}
            onChange={set("password")}
            minLength={8}
            required
            autoComplete="new-password"
          />
        </div>
        {form.role === "INSTRUCTOR" && (
          <div className="col-md-4">
            <input className="form-control" placeholder="Department" value={form.department} onChange={set("department")} />
          </div>
        )}
        <div className="col-12">
          <button className="btn btn-primary btn-sm">Create user</button>
        </div>
      </div>
    </form>
  );
}

// ---------------------------------------------------------------- Excel import

function ImportTab() {
  const [file, setFile] = useState<File | null>(null);
  const [report, setReport] = useState<ImportReport | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [students, setStudents] = useState(10000);

  async function upload(e: React.FormEvent) {
    e.preventDefault();
    if (!file) return;
    const form = new FormData();
    form.append("file", file);
    setBusy(true);
    setError(null);
    setReport(null);
    try {
      setReport(await api.upload<ImportReport>("/admin/import", form));
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="row g-4">
      <div className="col-lg-5">
        <div className="card border-0 shadow-sm mb-3">
          <div className="card-body">
            <h2 className="h6">1. Get a sample workbook</h2>
            <p className="small text-secondary">
              Generated fake data (fixed seed) with sheets Instructors, Students, Courses, Modules, Lessons,
              Assignments and Enrollments.
            </p>
            <div className="input-group input-group-sm mb-2">
              <span className="input-group-text">Students</span>
              <input
                type="number"
                min={1}
                max={50000}
                className="form-control"
                value={students}
                onChange={(e) => setStudents(Number(e.target.value))}
              />
            </div>
            <div className="d-flex gap-2 flex-wrap">
              <a className="btn btn-outline-primary btn-sm" href={`/api/admin/import/sample?students=${students}`}>
                Download valid file
              </a>
              <a
                className="btn btn-outline-danger btn-sm"
                href={`/api/admin/import/sample?students=${Math.min(students, 200)}&invalid=true`}
              >
                Download file with errors
              </a>
            </div>
          </div>
        </div>
        <form className="card border-0 shadow-sm" onSubmit={upload}>
          <div className="card-body">
            <h2 className="h6">2. Upload and import</h2>
            <input
              type="file"
              accept=".xlsx"
              className="form-control mb-2"
              onChange={(e) => setFile(e.target.files?.[0] ?? null)}
            />
            <button className="btn btn-primary" disabled={!file || busy}>
              {busy ? "Importing…" : "Import"}
            </button>
            <p className="small text-secondary mt-2 mb-0">
              Every row is validated. Valid rows are saved in one transaction with JDBC batch inserts; invalid rows
              are listed below with the reason. Imported users can log in after an admin activates them.
            </p>
          </div>
        </form>
      </div>
      <div className="col-lg-7">
        <ErrorAlert error={error} />
        {busy && <Spinner label="Reading and validating the workbook…" />}
        {report && (
          <div className="card border-0 shadow-sm">
            <div className="card-body">
              <h2 className="h6">
                Import finished in {(report.durationMs / 1000).toFixed(1)} s · {report.rowsRead.toLocaleString()} rows
                read
              </h2>
              <table className="table table-sm">
                <tbody>
                  {Object.entries(report.imported).map(([sheet, n]) => (
                    <tr key={sheet}>
                      <td>{sheet}</td>
                      <td className="text-end text-success">{n.toLocaleString()} imported</td>
                    </tr>
                  ))}
                  <tr>
                    <td className="fw-semibold">Rejected rows</td>
                    <td className={`text-end fw-semibold ${report.rejected ? "text-danger" : ""}`}>{report.rejected}</td>
                  </tr>
                </tbody>
              </table>
              {report.errors.length > 0 && (
                <>
                  <h3 className="h6 text-danger">Rejected rows</h3>
                  <div className="table-responsive" style={{ maxHeight: 360 }}>
                    <table className="table table-sm small">
                      <thead>
                        <tr>
                          <th>Sheet</th>
                          <th>Row</th>
                          <th>Reason</th>
                        </tr>
                      </thead>
                      <tbody>
                        {report.errors.map((e, i) => (
                          <tr key={i}>
                            <td>{e.sheet}</td>
                            <td>{e.row}</td>
                            <td>{e.message}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  {report.errorsTruncated && <p className="small text-secondary">Only the first 300 errors are shown.</p>}
                </>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- benchmark

function Benchmark() {
  const [lookups, setLookups] = useState(1000);
  const [report, setReport] = useState<BenchmarkReport | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function run() {
    setBusy(true);
    setError(null);
    try {
      setReport(await api.get<BenchmarkReport>(`/admin/benchmark?lookups=${lookups}`));
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  }

  const maxSearch = report ? Math.max(...report.search.map((s) => s.avgMicrosPerLookup)) : 1;
  const maxSort = report ? Math.max(...report.sort.map((s) => s.totalMs)) : 1;

  return (
    <>
      <p className="text-secondary">
        Loads all students from PostgreSQL into memory and times different algorithms in Java on exactly the same data
        (System.nanoTime, after a warm-up run).
      </p>
      <div className="d-flex gap-2 align-items-center mb-3">
        <div className="input-group" style={{ maxWidth: 260 }}>
          <span className="input-group-text">Lookups</span>
          <input
            type="number"
            min={10}
            max={5000}
            className="form-control"
            value={lookups}
            onChange={(e) => setLookups(Number(e.target.value))}
          />
        </div>
        <button className="btn btn-primary" onClick={run} disabled={busy}>
          {busy ? "Running…" : "Run benchmark"}
        </button>
      </div>
      <ErrorAlert error={error} />
      {report && (
        <>
          <h2 className="h5">
            Search: find a student by email ({report.lookups.toLocaleString()} lookups in{" "}
            {report.students.toLocaleString()} students)
          </h2>
          <div className="table-responsive card border-0 shadow-sm mb-4">
            <table className="table mb-0">
              <thead>
                <tr>
                  <th>Algorithm</th>
                  <th>Complexity</th>
                  <th className="text-end">Preparation</th>
                  <th className="text-end">Avg per lookup</th>
                  <th style={{ width: "30%" }} />
                </tr>
              </thead>
              <tbody>
                {report.search.map((s) => (
                  <tr key={s.algorithm}>
                    <td>{s.algorithm}</td>
                    <td>
                      <code>{s.complexity}</code>
                    </td>
                    <td className="text-end">{s.setupMs.toFixed(2)} ms</td>
                    <td className="text-end fw-semibold">{s.avgMicrosPerLookup.toFixed(3)} µs</td>
                    <td>
                      <div className="bar" style={{ width: `${(s.avgMicrosPerLookup / maxSearch) * 100}%` }} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <h2 className="h5">Sort: students by last name, first name</h2>
          <div className="table-responsive card border-0 shadow-sm">
            <table className="table mb-0">
              <thead>
                <tr>
                  <th>Algorithm</th>
                  <th>Complexity</th>
                  <th className="text-end">Items</th>
                  <th className="text-end">Time</th>
                  <th style={{ width: "30%" }} />
                </tr>
              </thead>
              <tbody>
                {report.sort.map((s) => (
                  <tr key={s.algorithm}>
                    <td>
                      {s.algorithm} {s.correct ? "" : "⚠️"}
                    </td>
                    <td>
                      <code>{s.complexity}</code>
                    </td>
                    <td className="text-end">{s.itemsSorted.toLocaleString()}</td>
                    <td className="text-end fw-semibold">{s.totalMs.toFixed(2)} ms</td>
                    <td>
                      <div className="bar" style={{ width: `${(s.totalMs / maxSort) * 100}%` }} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="small text-secondary mt-2">{report.note}</p>
        </>
      )}
    </>
  );
}

export default function AdminPage() {
  return (
    <RequireRole roles={["ADMIN"]}>
      <AdminDashboard />
    </RequireRole>
  );
}
