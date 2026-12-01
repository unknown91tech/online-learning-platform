// TypeScript mirrors of the Java DTOs returned by the Spring Boot API.

export type Role = "STUDENT" | "INSTRUCTOR" | "ADMIN";
export type LessonType = "VIDEO" | "TEXT";

export interface User {
  id: number;
  role: Role;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
}

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface CourseSummary {
  id: number;
  title: string;
  description: string | null;
  category: string;
  startDate: string;
  endDate: string;
  instructorId: number;
  instructorName: string;
  enrollmentCount: number;
  lessonCount: number;
}

export interface Lesson {
  id: number;
  type: LessonType;
  title: string;
  durationMin: number;
  orderIndex: number;
  content: string | null;
  completed: boolean | null;
}

export interface Module {
  id: number;
  title: string;
  orderIndex: number;
  lessons: Lesson[];
}

export interface Submission {
  id: number;
  content: string;
  submittedAt: string;
  late: boolean;
  grade: number | null;
  feedback: string | null;
  passed: boolean;
}

export interface Assignment {
  id: number;
  title: string;
  description: string | null;
  deadline: string;
  maxPoints: number;
  passPoints: number;
  deadlinePassed: boolean;
  mySubmission: Submission | null;
}

export interface Completion {
  totalLessons: number;
  completedLessons: number;
  totalAssignments: number;
  passedAssignments: number;
  lessonPercent: number;
  complete: boolean;
}

export interface CourseDetail {
  id: number;
  title: string;
  description: string | null;
  category: string;
  startDate: string;
  endDate: string;
  passMarkPercent: number;
  ended: boolean;
  /** Taken out of the catalog by the instructor; enrolled students keep access. */
  archived: boolean;
  instructorId: number;
  instructorName: string;
  enrollmentCount: number;
  lessonCount: number;
  viewerAccess: "PUBLIC" | "ENROLLED" | "OWNER";
  enrollmentStatus: "ACTIVE" | "COMPLETED" | "DROPPED" | null;
  modules: Module[];
  assignments: Assignment[];
  progress: Completion | null;
  certificateCode: string | null;
}

export interface CourseProgress {
  courseId: number;
  title: string;
  category: string;
  endDate: string;
  archived: boolean;
  instructorName: string;
  status: string;
  enrolledAt: string;
  totalLessons: number;
  completedLessons: number;
  certificateCode: string | null;
}

export interface Certificate {
  verificationCode: string;
  courseId: number;
  courseTitle: string;
  studentName: string;
  instructorName: string;
  issuedAt: string;
}

export interface ProgressResult {
  progress: Completion;
  certificate: Certificate | null;
  certificateIssuedNow: boolean;
}

export interface CourseStats {
  id: number;
  title: string;
  category: string;
  startDate: string;
  endDate: string;
  archived: boolean;
  students: number;
  completed: number;
  ungraded: number;
  averageScorePercent: number | null;
}

export interface GradebookRow {
  submissionId: number;
  assignmentId: number;
  assignmentTitle: string;
  maxPoints: number;
  deadline: string;
  studentId: number;
  studentName: string;
  studentEmail: string;
  content: string;
  submittedAt: string;
  late: boolean;
  grade: number | null;
  feedback: string | null;
}

export interface StudentInCourse {
  studentId: number;
  name: string;
  email: string;
  status: string;
  enrolledAt: string;
  completedLessons: number;
  submissions: number;
}

export interface UserRow {
  id: number;
  role: Role;
  firstName: string;
  lastName: string;
  email: string;
  activated: boolean;
  createdAt: string;
  enrollments: number;
}

export interface RowError {
  sheet: string;
  row: number;
  message: string;
}

export interface ImportReport {
  rowsRead: number;
  imported: Record<string, number>;
  rejected: number;
  errors: RowError[];
  errorsTruncated: boolean;
  durationMs: number;
}

export interface SearchResult {
  algorithm: string;
  complexity: string;
  datasetSize: number;
  lookups: number;
  setupMs: number;
  totalMs: number;
  avgMicrosPerLookup: number;
  found: number;
}

export interface SortResult {
  algorithm: string;
  complexity: string;
  itemsSorted: number;
  totalMs: number;
  correct: boolean;
}

export interface BenchmarkReport {
  students: number;
  lookups: number;
  search: SearchResult[];
  sort: SortResult[];
  note: string;
}

/** AI practice quiz as the student first sees it: questions and options only, no answers. */
export interface QuizQuestion {
  number: number;
  question: string;
  options: string[];
}

export interface Quiz {
  quizId: string;
  lessonId: number;
  title: string;
  questions: QuizQuestion[];
}

/** After submitting: the right answer and an explanation for every question. */
export interface QuizAnswer extends QuizQuestion {
  chosenAnswer: number;
  correctAnswer: number;
  correct: boolean;
  explanation: string;
}

export interface QuizResult {
  score: number;
  total: number;
  questions: QuizAnswer[];
}
