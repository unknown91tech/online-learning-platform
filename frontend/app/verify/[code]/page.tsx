"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { api, ApiError, errorText } from "@/lib/api";
import type { Certificate } from "@/lib/types";
import { formatDate } from "@/lib/format";
import { Spinner } from "@/components/ui";

export default function VerifyPage() {
  const { code } = useParams<{ code: string }>();
  const [cert, setCert] = useState<Certificate | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<Certificate>(`/certificates/verify/${encodeURIComponent(decodeURIComponent(code))}`)
      .then(setCert)
      .catch((e) =>
        setError(e instanceof ApiError && e.status === 404 ? "We couldn't find a certificate with that code. Check for typos; the letters O and 0 are easy to mix up." : errorText(e)),
      );
  }, [code]);

  if (error) {
    return (
      <div className="mx-auto" style={{ maxWidth: "36rem" }}>
        <h1 className="h2 mb-3">Not found</h1>
        <div className="alert alert-danger">{error}</div>
        <Link href="/verify" className="btn btn-outline-secondary">
          Try another code
        </Link>
      </div>
    );
  }
  if (!cert) return <Spinner label="Checking the code…" />;

  return (
    <div className="mx-auto" style={{ maxWidth: "48rem" }}>
      <div className="alert alert-success no-print rise">
        This certificate is genuine. It was issued by eLearn on {formatDate(cert.issuedAt)}.
      </div>
      <div className="certificate rounded-4 px-4 py-5 p-md-5 text-center rise" style={{ animationDelay: "80ms" }}>
        <div className="cert-kicker">Certificate of completion</div>
        <p className="mt-4 mb-0 text-secondary">This is to confirm that</p>
        <div className="cert-name">{cert.studentName}</div>
        <p className="mb-1 text-secondary">completed every lesson and passed every assignment in</p>
        <h2 className="h3 mb-4">{cert.courseTitle}</h2>
        <div className="d-flex justify-content-center gap-4 flex-wrap small text-secondary">
          <span>Instructor: {cert.instructorName}</span>
          <span className="num">Issued {formatDate(cert.issuedAt)}</span>
        </div>
        <div className="mt-4">
          <code>{cert.verificationCode}</code>
        </div>
      </div>
      <div className="text-center mt-3 no-print">
        <button className="btn btn-outline-secondary btn-sm" onClick={() => window.print()}>
          Print or save as PDF
        </button>
      </div>
    </div>
  );
}
