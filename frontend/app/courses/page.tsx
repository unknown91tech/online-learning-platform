"use client";

import { useEffect, useState } from "react";
import { api, errorText, query } from "@/lib/api";
import type { CourseSummary, Page } from "@/lib/types";
import { CourseCard, CourseGridSkeleton } from "@/components/CourseCard";
import { EmptyState, ErrorAlert, PageHead, Pagination } from "@/components/ui";

const SIZE = 12;

/** Catalog: search, filter and sort are done by the Java backend (SQL), not in the browser. */
export default function CatalogPage() {
  const [search, setSearch] = useState("");
  const [debounced, setDebounced] = useState("");
  const [category, setCategory] = useState("");
  const [sort, setSort] = useState("title");
  const [page, setPage] = useState(0);
  const [categories, setCategories] = useState<string[]>([]);
  const [result, setResult] = useState<Page<CourseSummary> | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api.get<string[]>("/courses/categories").then(setCategories).catch(() => setCategories([]));
  }, []);

  useEffect(() => {
    const t = setTimeout(() => setDebounced(search), 300);
    return () => clearTimeout(t);
  }, [search]);

  useEffect(() => {
    setPage(0);
  }, [debounced, category, sort]);

  useEffect(() => {
    let cancelled = false;
    api
      .get<Page<CourseSummary>>(`/courses${query({ search: debounced, category, sort, page, size: SIZE })}`)
      .then((r) => !cancelled && (setResult(r), setError(null)))
      .catch((e) => !cancelled && setError(errorText(e)));
    return () => {
      cancelled = true;
    };
  }, [debounced, category, sort, page]);

  return (
    <>
      <PageHead
        title="Courses"
        intro="Everything that's on offer right now. Search by topic or by the name of the person teaching it."
      />
      <div className="row g-2 mb-4">
        <div className="col-md-6">
          <label className="visually-hidden" htmlFor="courseSearch">
            Search courses
          </label>
          <div className="search-field">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
              <circle cx="11" cy="11" r="7" />
              <path d="m20 20-3.5-3.5" />
            </svg>
            <input
              id="courseSearch"
              className="form-control"
              placeholder="Try “SQL”, “design” or a teacher's name"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
        </div>
        <div className="col-6 col-md-3">
          <label className="visually-hidden" htmlFor="courseCategory">
            Category
          </label>
          <select id="courseCategory" className="form-select" value={category} onChange={(e) => setCategory(e.target.value)}>
            <option value="">Every category</option>
            {categories.map((c) => (
              <option key={c}>{c}</option>
            ))}
          </select>
        </div>
        <div className="col-6 col-md-3">
          <label className="visually-hidden" htmlFor="courseSort">
            Sort by
          </label>
          <select id="courseSort" className="form-select" value={sort} onChange={(e) => setSort(e.target.value)}>
            <option value="title">A to Z</option>
            <option value="popular">Most students</option>
            <option value="newest">Newest first</option>
            <option value="startDate">Starting soonest</option>
          </select>
        </div>
      </div>
      <ErrorAlert error={error} />
      {result === null ? (
        <CourseGridSkeleton />
      ) : result.total === 0 ? (
        <EmptyState title="Nothing matches that">
          <p className="mb-3">Try a shorter search word, or look in every category.</p>
          <button
            className="btn btn-outline-secondary btn-sm"
            onClick={() => {
              setSearch("");
              setCategory("");
            }}
          >
            Clear search
          </button>
        </EmptyState>
      ) : (
        <>
          <p className="small text-secondary num mb-3">
            {result.total === 1 ? "1 course" : `${result.total.toLocaleString()} courses`}
            {debounced && <> matching “{debounced}”</>}
            {category && <> in {category}</>}
          </p>
          <div className="row g-3">
            {result.items.map((c) => (
              <div className="col-md-6 col-lg-4" key={c.id}>
                <CourseCard course={c} />
              </div>
            ))}
          </div>
          <Pagination page={page} size={SIZE} total={result.total} onPage={setPage} />
        </>
      )}
    </>
  );
}
