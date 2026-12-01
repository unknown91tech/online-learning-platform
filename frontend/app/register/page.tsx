"use client";

import Link from "next/link";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { api, errorText } from "@/lib/api";
import { homeFor, useAuth } from "@/components/AuthProvider";
import { ErrorAlert } from "@/components/ui";

type SignupRole = "STUDENT" | "INSTRUCTOR";

const INTRO: Record<SignupRole, { eyebrow: string; title: string; text: string }> = {
  STUDENT: {
    eyebrow: "Free student account",
    title: "Start with one course. See how it goes.",
    text: "It takes a minute. After that you can enrol in any open course, and leave again if it isn't for you.",
  },
  INSTRUCTOR: {
    eyebrow: "Instructor account",
    title: "Teach what you know.",
    text: "Create a course, add video and text lessons, set assignments and grade your students' work.",
  },
};

export default function RegisterPage() {
  const { login } = useAuth();
  const router = useRouter();
  const [role, setRole] = useState<SignupRole>("STUDENT");
  const [form, setForm] = useState({
    firstName: "",
    lastName: "",
    email: "",
    password: "",
    dateOfBirth: "",
    department: "",
  });
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [key]: e.target.value });

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await api.post("/auth/register", {
        firstName: form.firstName,
        lastName: form.lastName,
        email: form.email,
        password: form.password,
        role,
        dateOfBirth: role === "STUDENT" ? form.dateOfBirth || null : null,
        department: role === "INSTRUCTOR" ? form.department || null : null,
      });
      const user = await login(form.email, form.password);
      router.push(role === "STUDENT" ? "/courses" : homeFor(user));
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  }

  const intro = INTRO[role];

  return (
    <div className="auth-wrap">
      <div className="auth-aside rise">
        <span className="eyebrow">{intro.eyebrow}</span>
        <h1>{intro.title}</h1>
        <p>{intro.text}</p>
      </div>

      <div className="surface auth-card rise" style={{ animationDelay: "80ms" }}>
        <h2 className="h4 mb-3">Create your account</h2>
        <ErrorAlert error={error} />
        <form onSubmit={onSubmit} className="row g-3">
          <fieldset className="col-12">
            <legend className="form-label fs-6 mb-2">I want to</legend>
            <div className="btn-group w-100" role="group">
              <input
                type="radio"
                className="btn-check"
                name="role"
                id="roleStudent"
                checked={role === "STUDENT"}
                onChange={() => setRole("STUDENT")}
              />
              <label className="btn btn-outline-primary" htmlFor="roleStudent">
                Learn (student)
              </label>
              <input
                type="radio"
                className="btn-check"
                name="role"
                id="roleInstructor"
                checked={role === "INSTRUCTOR"}
                onChange={() => setRole("INSTRUCTOR")}
              />
              <label className="btn btn-outline-primary" htmlFor="roleInstructor">
                Teach (instructor)
              </label>
            </div>
          </fieldset>
          <div className="col-sm-6">
            <label className="form-label" htmlFor="firstName">
              First name
            </label>
            <input id="firstName" className="form-control" value={form.firstName} onChange={set("firstName")} required />
          </div>
          <div className="col-sm-6">
            <label className="form-label" htmlFor="lastName">
              Last name
            </label>
            <input id="lastName" className="form-control" value={form.lastName} onChange={set("lastName")} required />
          </div>
          <div className="col-12">
            <label className="form-label" htmlFor="regEmail">
              Email
            </label>
            <input
              id="regEmail"
              type="email"
              className="form-control"
              value={form.email}
              onChange={set("email")}
              required
              autoComplete="email"
            />
          </div>
          <div className="col-sm-6">
            <label className="form-label" htmlFor="regPassword">
              Password
            </label>
            <input
              id="regPassword"
              type="password"
              className="form-control"
              value={form.password}
              onChange={set("password")}
              minLength={8}
              required
              autoComplete="new-password"
            />
            <div className="form-text">8 characters or more.</div>
          </div>
          {role === "STUDENT" ? (
            <div className="col-sm-6">
              <label className="form-label" htmlFor="dob">
                Date of birth <span className="text-secondary fw-normal">(optional)</span>
              </label>
              <input id="dob" type="date" className="form-control" value={form.dateOfBirth} onChange={set("dateOfBirth")} />
            </div>
          ) : (
            <div className="col-sm-6">
              <label className="form-label" htmlFor="department">
                Department <span className="text-secondary fw-normal">(optional)</span>
              </label>
              <input
                id="department"
                className="form-control"
                value={form.department}
                onChange={set("department")}
                maxLength={100}
                placeholder="e.g. Computer Science"
              />
            </div>
          )}
          <div className="col-12 pt-1">
            <button className="btn btn-primary w-100" disabled={busy}>
              {busy ? "Setting up your account…" : role === "STUDENT" ? "Create student account" : "Create instructor account"}
            </button>
          </div>
        </form>
        <p className="small text-secondary mt-3 mb-0">
          Already have an account? <Link href="/login">Log in</Link>
        </p>
      </div>
    </div>
  );
}
