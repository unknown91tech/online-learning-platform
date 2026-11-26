"use client";

import Link from "next/link";
import { Suspense, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { homeFor, useAuth } from "@/components/AuthProvider";
import { ErrorAlert } from "@/components/ui";
import { errorText } from "@/lib/api";

// Local demo accounts (see README). The password is not shown here.
// Only listed when running locally (`npm run dev`): on the public site this list would point every
// visitor to the admin account.
const SHOW_DEMO_ACCOUNTS = process.env.NODE_ENV === "development";
const DEMO_ACCOUNTS = [
  { email: "student@elearning.test", who: "Mia, student" },
  { email: "student2@elearning.test", who: "Arjun, student" },
  { email: "instructor@elearning.test", who: "Laura, instructor" },
  { email: "admin@elearning.test", who: "Admin" },
];

function LoginForm() {
  const { login } = useAuth();
  const router = useRouter();
  const next = useSearchParams().get("next");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const user = await login(email, password);
      router.push(next && next.startsWith("/") ? next : homeFor(user));
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-wrap">
      <div className="auth-aside rise">
        <span className="eyebrow">Welcome back</span>
        <h1>Pick up where you left off.</h1>
        <p>Your progress, grades and certificates are saved to your account, so you can switch devices any time.</p>
      </div>

      <div className="surface auth-card rise" style={{ animationDelay: "80ms" }}>
        <h2 className="h4 mb-3">Log in</h2>
        <ErrorAlert error={error} />
        <form onSubmit={onSubmit}>
          <div className="mb-3">
            <label className="form-label" htmlFor="email">
              Email
            </label>
            <input
              id="email"
              type="email"
              className="form-control"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              autoComplete="username"
              placeholder="you@example.com"
            />
          </div>
          <div className="mb-4">
            <label className="form-label" htmlFor="password">
              Password
            </label>
            <input
              id="password"
              type="password"
              className="form-control"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
            />
          </div>
          <button className="btn btn-primary w-100" disabled={busy}>
            {busy ? "Logging in…" : "Log in"}
          </button>
        </form>
        <p className="small text-secondary mt-3 mb-0">
          New here? <Link href="/register">Create a student account</Link>
        </p>

        {SHOW_DEMO_ACCOUNTS && (
          <div className="demo-accounts">
            <div className="text-secondary mb-2">Trying it out? Click an account to fill in the email:</div>
            {DEMO_ACCOUNTS.map((a) => (
              <button type="button" key={a.email} onClick={() => setEmail(a.email)}>
                <span>{a.email}</span>
                <span>{a.who}</span>
              </button>
            ))}
            <div className="text-secondary mt-2">The password is in the project README.</div>
          </div>
        )}
      </div>
    </div>
  );
}

export default function LoginPage() {
  return (
    <Suspense>
      <LoginForm />
    </Suspense>
  );
}
