"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api, errorText } from "@/lib/api";
import type { Certificate } from "@/lib/types";
import { formatDate } from "@/lib/format";
import { RequireRole } from "@/components/RequireRole";
import { EmptyState, ErrorAlert, PageHead, Spinner } from "@/components/ui";

function Certificates() {
  const [items, setItems] = useState<Certificate[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<Certificate[]>("/student/certificates")
      .then(setItems)
      .catch((e) => setError(errorText(e)));
  }, []);

  if (!items) return error ? <ErrorAlert error={error} /> : <Spinner />;
  return (
    <>
      <PageHead
        title="Certificates"
        intro="Each one has its own code. Share the link with anyone who needs to check it, such as an employer."
      />
      {items.length === 0 && (
        <EmptyState title="None yet, but you're on your way">
          <p className="mb-0">
            A certificate is issued automatically once you&apos;ve finished every lesson in a course and passed every
            assignment.
          </p>
        </EmptyState>
      )}
      <div className="row g-3">
        {items.map((c) => (
          <div className="col-md-6 rise" key={c.verificationCode}>
            <article className="surface p-4 h-100">
              <span className="eyebrow">Completed {formatDate(c.issuedAt)}</span>
              <h2 className="h4">{c.courseTitle}</h2>
              <p className="small text-secondary mb-3">Taught by {c.instructorName}</p>
              <div className="d-flex align-items-center gap-3 flex-wrap">
                <code>{c.verificationCode}</code>
                <Link href={`/verify/${c.verificationCode}`} className="btn btn-outline-secondary btn-sm ms-auto">
                  Open and share
                </Link>
              </div>
            </article>
          </div>
        ))}
      </div>
    </>
  );
}

export default function CertificatesPage() {
  return (
    <RequireRole roles={["STUDENT"]}>
      <Certificates />
    </RequireRole>
  );
}
