"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { CourseSummary, Page } from "@/lib/types";
import { CourseCard, CourseGridSkeleton } from "@/components/CourseCard";
import { homeFor, useAuth } from "@/components/AuthProvider";
import { EmptyState } from "@/components/ui";

export default function HomePage() {
  const { user } = useAuth();
  const [popular, setPopular] = useState<CourseSummary[] | null>(null);

  useEffect(() => {
    api
      .get<Page<CourseSummary>>("/courses?sort=popular&size=6")
      .then((p) => setPopular(p.items))
      .catch(() => setPopular([]));
  }, []);

  return (
    <>
      <section className="home-hero">
        <div className="rise">
          <span className="eyebrow">Self-paced courses, real feedback</span>
          <h1>
            Learn something properly, <em>one lesson</em> at a time.
          </h1>
          <p className="lead mb-4">
            Pick a course, work through the lessons when it suits you and hand in your assignments before the
            deadline. Your instructor grades them, and you can see exactly how far you&apos;ve got.
          </p>
          <div className="d-flex gap-2 flex-wrap align-items-center">
            <Link href="/courses" className="btn btn-primary btn-lg">
              Find a course
            </Link>
            {user ? (
              <Link href={homeFor(user)} className="btn btn-outline-secondary btn-lg">
                Back to where I left off
              </Link>
            ) : (
              <Link href="/register" className="btn btn-outline-secondary btn-lg">
                Create a free account
              </Link>
            )}
          </div>
        </div>

        <aside className="surface how-it-works rise" style={{ animationDelay: "120ms" }}>
          <h2>How a course works</h2>
          <ol>
            <li>
              <div>
                <strong>Enrol</strong>
                <span>Any course that hasn&apos;t ended yet. You can leave and come back later.</span>
              </div>
            </li>
            <li>
              <div>
                <strong>Watch and read</strong>
                <span>Lessons are short videos or texts, grouped into modules. Tick them off as you go.</span>
              </div>
            </li>
            <li>
              <div>
                <strong>Hand in assignments</strong>
                <span>Submit before the deadline. Late work is still accepted, just marked as late.</span>
              </div>
            </li>
            <li>
              <div>
                <strong>Get your certificate</strong>
                <span>
                  Finish every lesson and pass every assignment, and it&apos;s issued automatically, with a code
                  anyone can check.
                </span>
              </div>
            </li>
          </ol>
        </aside>
      </section>

      <section>
        <div className="section-head">
          <h2>What people are taking right now</h2>
          <Link href="/courses" className="link-quiet">
            All courses →
          </Link>
        </div>
        {popular === null ? (
          <CourseGridSkeleton />
        ) : popular.length === 0 ? (
          <EmptyState title="No courses yet">
            <p className="mb-0">Once an instructor publishes a course, it shows up here.</p>
          </EmptyState>
        ) : (
          <div className="row g-3">
            {popular.map((c, i) => (
              <div className="col-md-6 col-lg-4 rise" style={{ animationDelay: `${i * 50}ms` }} key={c.id}>
                <CourseCard course={c} />
              </div>
            ))}
          </div>
        )}
      </section>
    </>
  );
}
