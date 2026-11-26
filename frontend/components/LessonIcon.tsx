import type { LessonType } from "@/lib/types";

/** Small line icons for lessons: play (video), page (text), check (done). */
export function LessonIcon({ type, done }: { type: LessonType; done?: boolean }) {
  const common = {
    width: 18,
    height: 18,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.75,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    "aria-hidden": true,
    className: `lesson-icon ${done ? "is-done" : ""}`,
  };
  if (done) {
    return (
      <svg {...common}>
        <circle cx="12" cy="12" r="9" />
        <path d="m8 12.5 2.6 2.5L16 9.5" />
      </svg>
    );
  }
  if (type === "VIDEO") {
    return (
      <svg {...common}>
        <circle cx="12" cy="12" r="9" />
        <path d="M10.2 8.8v6.4l5-3.2-5-3.2Z" />
      </svg>
    );
  }
  return (
    <svg {...common}>
      <path d="M7 3.5h7l4 4v13H7z" />
      <path d="M14 3.5v4h4M10 12h5M10 15.5h5" />
    </svg>
  );
}
