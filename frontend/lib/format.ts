const dateFmt = new Intl.DateTimeFormat("en-GB", { day: "2-digit", month: "short", year: "numeric" });
const dateTimeFmt = new Intl.DateTimeFormat("en-GB", {
  day: "2-digit",
  month: "short",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
});

/** "2026-11-25" (a LocalDate from Java) -> "25 Nov 2026" */
export function formatDate(value: string | null | undefined): string {
  if (!value) return "–";
  const d = value.length === 10 ? new Date(`${value}T00:00:00`) : new Date(value);
  return dateFmt.format(d);
}

/** ISO instant -> "25 Nov 2026, 23:59" in the browser's time zone */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return "–";
  return dateTimeFmt.format(new Date(value));
}

/** ISO instant -> value for <input type="datetime-local"> */
export function toLocalInput(value: string | null | undefined): string {
  if (!value) return "";
  const d = new Date(value);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** <input type="datetime-local"> value -> ISO instant for the API */
export function fromLocalInput(value: string): string {
  return new Date(value).toISOString();
}

export function percent(done: number, total: number): number {
  return total === 0 ? 0 : Math.round((done * 100) / total);
}
