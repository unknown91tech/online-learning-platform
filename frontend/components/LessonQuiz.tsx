"use client";

import { useState } from "react";
import { api, errorText } from "@/lib/api";
import type { Lesson, Quiz, QuizResult } from "@/lib/types";
import { ErrorAlert, Spinner } from "./ui";

type Phase = "idle" | "loading" | "answering" | "submitting" | "done";

const LETTERS = ["A", "B", "C", "D"];

/**
 * AI practice quiz for one lesson. The backend builds 5 questions from the lesson text (for a video: from
 * the readings of the same module) and keeps the answers until the student submits. Nothing is graded or
 * saved: it's practice.
 */
export function LessonQuiz({ lesson }: { lesson: Lesson }) {
  const [phase, setPhase] = useState<Phase>("idle");
  const [quiz, setQuiz] = useState<Quiz | null>(null);
  const [answers, setAnswers] = useState<(number | null)[]>([]);
  const [result, setResult] = useState<QuizResult | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function generate() {
    setPhase("loading");
    setError(null);
    setResult(null);
    try {
      const q = await api.post<Quiz>(`/student/lessons/${lesson.id}/quiz`);
      setQuiz(q);
      setAnswers(q.questions.map(() => null));
      setPhase("answering");
    } catch (e) {
      setError(errorText(e));
      setQuiz(null);
      setPhase("idle");
    }
  }

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (!quiz) return;
    setPhase("submitting");
    setError(null);
    try {
      setResult(await api.post<QuizResult>(`/student/quizzes/${quiz.quizId}/submit`, { answers }));
      setPhase("done");
    } catch (err) {
      setError(errorText(err));
      setPhase("answering");
    }
  }

  const answered = answers.filter((a) => a !== null).length;

  return (
    <section className="ai-quiz mt-5 pt-4 border-top" aria-labelledby={`quiz-${lesson.id}`}>
      <div className="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
        <div>
          <span className="eyebrow">Practice</span>
          <h2 className="h4 mb-1" id={`quiz-${lesson.id}`}>
            {quiz?.title ?? "Test yourself with an AI quiz"}
          </h2>
          <p className="small text-secondary mb-0">
            5 multiple-choice questions written by AI from{" "}
            {lesson.type === "VIDEO" ? "the readings in this module" : "this lesson"}. Just for practice: nothing is
            graded or saved.
          </p>
        </div>
        {(phase === "idle" || phase === "done") && (
          <button className="btn btn-outline-primary btn-sm" onClick={generate}>
            {phase === "done" ? "Generate another quiz" : "Generate AI quiz"}
          </button>
        )}
      </div>

      <ErrorAlert error={error} onClose={() => setError(null)} />

      {phase === "loading" && <Spinner label="Writing 5 questions about this lesson… this can take a few seconds." />}

      {(phase === "answering" || phase === "submitting") && quiz && (
        <form onSubmit={submit}>
          {quiz.questions.map((q, qi) => (
            <fieldset className="ai-quiz-question" key={q.number}>
              <legend className="fs-6 fw-semibold">
                {q.number}. {q.question}
              </legend>
              {q.options.map((option, oi) => {
                const id = `q${quiz.quizId}-${qi}-${oi}`;
                return (
                  <div className="form-check" key={oi}>
                    <input
                      className="form-check-input"
                      type="radio"
                      name={`q${qi}`}
                      id={id}
                      checked={answers[qi] === oi}
                      onChange={() => setAnswers(answers.map((a, i) => (i === qi ? oi : a)))}
                      disabled={phase === "submitting"}
                    />
                    <label className="form-check-label" htmlFor={id}>
                      <span className="ai-quiz-letter">{LETTERS[oi]}</span> {option}
                    </label>
                  </div>
                );
              })}
            </fieldset>
          ))}
          <div className="d-flex align-items-center gap-3">
            <button className="btn btn-primary" disabled={answered < quiz.questions.length || phase === "submitting"}>
              {phase === "submitting" ? "Checking…" : "Submit quiz"}
            </button>
            <span className="small text-secondary">
              {answered} of {quiz.questions.length} answered
            </span>
          </div>
        </form>
      )}

      {phase === "done" && result && (
        <div>
          <div className={`ai-quiz-score ${result.score === result.total ? "perfect" : ""}`} role="status">
            <strong>
              {result.score} / {result.total}
            </strong>{" "}
            {result.score === result.total
              ? "All correct. Nicely done."
              : result.score >= 3
                ? "Good work. Check the explanations for the ones you missed."
                : "Worth another read of the lesson. The explanations below show where to look."}
          </div>
          {result.questions.map((q) => (
            <div className="ai-quiz-question" key={q.number}>
              <p className="fw-semibold mb-2">
                <span className={q.correct ? "text-success" : "text-danger"} aria-label={q.correct ? "Correct" : "Wrong"}>
                  {q.correct ? "✓" : "✗"}
                </span>{" "}
                {q.number}. {q.question}
              </p>
              <ul className="list-unstyled mb-2">
                {q.options.map((option, oi) => {
                  const isCorrect = oi === q.correctAnswer;
                  const isChosen = oi === q.chosenAnswer;
                  return (
                    <li
                      key={oi}
                      className={`ai-quiz-option ${isCorrect ? "is-correct" : isChosen ? "is-wrong" : ""}`}
                    >
                      <span className="ai-quiz-letter">{LETTERS[oi]}</span> {option}
                      {isCorrect && <span className="ms-2 small fw-semibold">correct answer</span>}
                      {isChosen && !isCorrect && <span className="ms-2 small fw-semibold">your answer</span>}
                    </li>
                  );
                })}
              </ul>
              <p className="small text-secondary mb-0">{q.explanation}</p>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
