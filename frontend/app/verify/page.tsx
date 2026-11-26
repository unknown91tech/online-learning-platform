"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";

/** Public page: anyone (e.g. an employer) can check a certificate code. */
export default function VerifyFormPage() {
  const [code, setCode] = useState("");
  const router = useRouter();
  return (
    <div className="mx-auto" style={{ maxWidth: "36rem" }}>
      <div className="rise">
        <span className="eyebrow">For employers and anyone else</span>
        <h1 className="display-6 mb-3">Check a certificate</h1>
        <p className="text-secondary mb-4">
          Every certificate has a code like <code>CERT-7KQ2-M4XD-9PLA</code>. Type it in to see who earned it, for
          which course and when.
        </p>
      </div>
      <form
        className="d-flex gap-2 rise"
        style={{ animationDelay: "80ms" }}
        onSubmit={(e) => {
          e.preventDefault();
          if (code.trim()) router.push(`/verify/${encodeURIComponent(code.trim().toUpperCase())}`);
        }}
      >
        <label htmlFor="certCode" className="visually-hidden">
          Certificate code
        </label>
        <input
          id="certCode"
          className="form-control form-control-lg"
          style={{ fontFamily: "var(--bs-font-monospace)", letterSpacing: "0.04em" }}
          value={code}
          onChange={(e) => setCode(e.target.value)}
          placeholder="CERT-…"
          autoComplete="off"
        />
        <button className="btn btn-primary btn-lg">Check</button>
      </form>
    </div>
  );
}
