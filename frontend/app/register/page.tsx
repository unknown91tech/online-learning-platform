"use client";

import Link from "next/link";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { api, errorText } from "@/lib/api";
import { useAuth } from "@/components/AuthProvider";
import { ErrorAlert } from "@/components/ui";

export default function RegisterPage() {
  const { login } = useAuth();
  const router = useRouter();
  const [form, setForm] = useState({ firstName: "", lastName: "", email: "", password: "", dateOfBirth: "" });
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [key]: e.target.value });

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await api.post("/auth/register", { ...form, dateOfBirth: form.dateOfBirth || null });
      await login(form.email, form.password);
      router.push("/courses");
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-wrap">
      <div className="auth-aside rise">
        <span className="eyebrow">Free student account</span>
        <h1>Start with one course. See how it goes.</h1>
        <p>
          It takes a minute. After that you can enrol in any open course, and leave again if it isn&apos;t for you.
        </p>
        <p className="small text-secondary">
          Teaching a course? Instructor accounts are set up by an administrator.
        </p>
      </div>

      <div className="surface auth-card rise" style={{ animationDelay: "80ms" }}>
        <h2 className="h4 mb-3">Create your account</h2>
        <ErrorAlert error={error} />
        <form onSubmit={onSubmit} className="row g-3">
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
          <div className="col-sm-6">
            <label className="form-label" htmlFor="dob">
              Date of birth <span className="text-secondary fw-normal">(optional)</span>
            </label>
            <input id="dob" type="date" className="form-control" value={form.dateOfBirth} onChange={set("dateOfBirth")} />
          </div>
          <div className="col-12 pt-1">
            <button className="btn btn-primary w-100" disabled={busy}>
              {busy ? "Setting up your account…" : "Create account"}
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
