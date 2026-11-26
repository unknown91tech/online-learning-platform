import Link from "next/link";
import type { CourseSummary } from "@/lib/types";
import { formatDate } from "@/lib/format";

/** Same category always gets the same muted colour, so the catalog is easy to scan. */
export function toneFor(category: string): string {
  let h = 0;
  for (const ch of category) h = (h * 31 + ch.charCodeAt(0)) >>> 0;
  return `tone-${h % 6}`;
}

function shorten(text: string | null, max: number): string {
  if (!text) return "";
  if (text.length <= max) return text;
  const cut = text.slice(0, max);
  return `${cut.slice(0, cut.lastIndexOf(" ")).replace(/[,.;:]$/, "")}…`;
}

/** Letter for the cover: first letter of the last word ("Advanced Calculus" -> "C"), so titles that start alike still differ. */
function monogram(title: string): string {
  const words = title.trim().split(/\s+/);
  return (words[words.length - 1] || title).charAt(0).toUpperCase();
}

export function CourseCard({ course }: { course: CourseSummary }) {
  return (
    <article className="course-card">
      <div className={`course-cover ${toneFor(course.category)}`}>
        <span className="cat">{course.category}</span>
        <span className="monogram" aria-hidden="true">
          {monogram(course.title)}
        </span>
      </div>
      <div className="course-body">
        <h3>
          <Link href={`/courses/${course.id}`}>{course.title}</Link>
        </h3>
        <p className="desc">{shorten(course.description, 120)}</p>
        <div className="course-meta">
          <span className="who">{course.instructorName}</span>
          <span className="num">{course.lessonCount} lessons</span>
          <span className="num">
            {course.enrollmentCount === 0
              ? "No students yet"
              : course.enrollmentCount === 1
                ? "1 student"
                : `${course.enrollmentCount.toLocaleString()} students`}
          </span>
          <span className="num w-100">
            {formatDate(course.startDate)} – {formatDate(course.endDate)}
          </span>
        </div>
      </div>
    </article>
  );
}

export function CourseGridSkeleton({ count = 6 }: { count?: number }) {
  return (
    <div className="row g-3" aria-busy="true" aria-label="Loading courses">
      {Array.from({ length: count }, (_, i) => (
        <div className="col-md-6 col-lg-4" key={i}>
          <div className="skeleton" style={{ height: "17rem" }} />
        </div>
      ))}
    </div>
  );
}
