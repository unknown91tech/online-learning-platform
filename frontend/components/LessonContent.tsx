"use client";

import type { ReactNode } from "react";
import type { Lesson } from "@/lib/types";

type Block = { kind: "heading" | "paragraph" | "bullets" | "numbers" | "code"; lines: string[] };

const BULLET = /^- /;
const NUMBER = /^\d+\. /;

/**
 * Splits a reading into blocks. Supported: "## " headings, "- " and "1. " lists, ``` code blocks,
 * and paragraphs separated by a blank line. Plain text without any of this still shows as paragraphs.
 */
function parseReading(text: string): Block[] {
  const lines = text.replace(/\r\n/g, "\n").split("\n");
  const blocks: Block[] = [];
  let i = 0;
  while (i < lines.length) {
    const line = lines[i];
    if (line.trim() === "") {
      i++;
    } else if (line.startsWith("```")) {
      const code: string[] = [];
      i++;
      while (i < lines.length && !lines[i].startsWith("```")) code.push(lines[i++]);
      i++; // skip the closing fence
      blocks.push({ kind: "code", lines: code });
    } else if (line.startsWith("## ")) {
      blocks.push({ kind: "heading", lines: [line.slice(3)] });
      i++;
    } else if (BULLET.test(line) || NUMBER.test(line)) {
      const marker = BULLET.test(line) ? BULLET : NUMBER;
      const items: string[] = [];
      while (i < lines.length && marker.test(lines[i])) items.push(lines[i++].replace(marker, ""));
      blocks.push({ kind: marker === BULLET ? "bullets" : "numbers", lines: items });
    } else {
      const para: string[] = [];
      while (
        i < lines.length &&
        lines[i].trim() !== "" &&
        !lines[i].startsWith("```") &&
        !lines[i].startsWith("## ") &&
        !BULLET.test(lines[i]) &&
        !NUMBER.test(lines[i])
      ) {
        para.push(lines[i++].trim());
      }
      blocks.push({ kind: "paragraph", lines: [para.join(" ")] });
    }
  }
  return blocks;
}

/** `code` and **bold** inside a line. Everything else is plain text, so React escapes it. */
function inline(text: string): ReactNode[] {
  return text.split(/(`[^`]+`|\*\*[^*]+\*\*)/g).map((part, i) => {
    if (part.length > 2 && part.startsWith("`") && part.endsWith("`")) return <code key={i}>{part.slice(1, -1)}</code>;
    if (part.length > 4 && part.startsWith("**") && part.endsWith("**")) return <strong key={i}>{part.slice(2, -2)}</strong>;
    return part;
  });
}

function Reading({ text }: { text: string }) {
  return (
    <article className="lesson-text">
      {parseReading(text).map((block, i) => {
        switch (block.kind) {
          case "heading":
            return <h3 key={i}>{inline(block.lines[0])}</h3>;
          case "code":
            return (
              <pre key={i}>
                <code>{block.lines.join("\n")}</code>
              </pre>
            );
          case "bullets":
            return (
              <ul key={i}>
                {block.lines.map((item, j) => (
                  <li key={j}>{inline(item)}</li>
                ))}
              </ul>
            );
          case "numbers":
            return (
              <ol key={i}>
                {block.lines.map((item, j) => (
                  <li key={j}>{inline(item)}</li>
                ))}
              </ol>
            );
          default:
            return <p key={i}>{inline(block.lines[0])}</p>;
        }
      })}
    </article>
  );
}

/** Turns YouTube watch/short links into embeddable URLs. */
function youtubeEmbed(url: string): string | null {
  try {
    const u = new URL(url);
    if (u.hostname.includes("youtube.com")) {
      const id = u.searchParams.get("v");
      return id ? `https://www.youtube-nocookie.com/embed/${id}` : u.pathname.startsWith("/embed/") ? url : null;
    }
    if (u.hostname === "youtu.be") return `https://www.youtube-nocookie.com/embed${u.pathname}`;
  } catch {
    return null;
  }
  return null;
}

/** Shows a lesson: a video player for VIDEO lessons, formatted text for TEXT lessons. */
export function LessonContent({ lesson }: { lesson: Lesson }) {
  if (!lesson.content) {
    return <p className="text-secondary">Enroll in the course to see this lesson.</p>;
  }
  if (lesson.type === "VIDEO") {
    const embed = youtubeEmbed(lesson.content);
    if (embed) {
      return (
        <div className="ratio ratio-16x9">
          <iframe
            key={lesson.id}
            src={embed}
            title={lesson.title}
            allow="accelerometer; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
            referrerPolicy="strict-origin-when-cross-origin"
            allowFullScreen
            className="rounded"
          />
        </div>
      );
    }
    return (
      <div>
        <video key={lesson.id} src={lesson.content} controls className="w-100 rounded bg-dark" style={{ maxHeight: 420 }} />
        <p className="small mt-2">
          <a href={lesson.content} target="_blank" rel="noreferrer">
            Open video in a new tab
          </a>
        </p>
      </div>
    );
  }
  return <Reading text={lesson.content} />;
}
