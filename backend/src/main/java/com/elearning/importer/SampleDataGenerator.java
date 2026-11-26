package com.elearning.importer;

import com.elearning.common.AppTime;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Generates a realistic but fake Excel workbook for the import (GDPR: no real student data).
 * A fixed random seed means every team member generates exactly the same file.
 *
 * Default size for 10,000 students: 100 instructors, 200 courses, 1,000 modules, 4,000 lessons,
 * 600 assignments and 30,000 enrollments.
 *
 * Run from the command line to write a file:
 *   mvn -q exec:java ... or run main() in IntelliJ with arguments: [students] [outputFile] [--invalid]
 */
public class SampleDataGenerator {

    private static final long SEED = 2026L;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final List<String> FIRST_NAMES = List.of(
            "Max", "Anna", "Lukas", "Sophie", "Leon", "Marie", "Paul", "Emma", "Jonas", "Mia", "Felix", "Hannah",
            "Noah", "Lea", "Elias", "Lina", "Ben", "Clara", "Finn", "Laura", "Aarav", "Priya", "Rohan", "Ananya",
            "Omar", "Layla", "Mateo", "Sofia", "Chen", "Mei", "Yusuf", "Elif", "Lucas", "Julia", "David", "Sara",
            "Ivan", "Olga", "Kofi", "Amara", "Hiro", "Yuki", "Diego", "Valentina", "Arjun", "Isha", "Tom", "Nina");
    private static final List<String> LAST_NAMES = List.of(
            "Mueller", "Schmidt", "Schneider", "Fischer", "Weber", "Meyer", "Wagner", "Becker", "Schulz", "Hoffmann",
            "Koch", "Richter", "Klein", "Wolf", "Neumann", "Schwarz", "Sharma", "Patel", "Gupta", "Singh", "Khan",
            "Yilmaz", "Kaya", "Garcia", "Martinez", "Rossi", "Bianchi", "Kowalski", "Nowak", "Novak", "Silva",
            "Santos", "Tanaka", "Sato", "Wang", "Li", "Zhang", "Kim", "Park", "Okafor", "Mensah", "Ivanova", "Petrov");
    private static final List<String> CATEGORIES = List.of(
            "Programming", "Data Science", "Business", "Design", "Languages", "Mathematics", "Marketing", "Cloud");
    private static final List<List<String>> TOPICS = List.of(
            List.of("Java", "Python", "SQL", "Web Development", "Algorithms", "Spring Boot", "TypeScript"),
            List.of("Machine Learning", "Statistics", "Data Visualization", "Pandas", "Deep Learning"),
            List.of("Project Management", "Accounting", "Entrepreneurship", "Negotiation", "Leadership"),
            List.of("UX Design", "Typography", "Figma", "Colour Theory", "Product Design"),
            List.of("German A1", "German B1", "Business English", "Spanish", "French"),
            List.of("Linear Algebra", "Calculus", "Discrete Mathematics", "Probability"),
            List.of("Digital Marketing", "SEO", "Social Media", "Brand Strategy"),
            List.of("AWS Basics", "Docker", "Kubernetes", "DevOps", "Cloud Security"));
    private static final List<String> LEVELS = List.of(
            "Introduction to", "Foundations of", "Practical", "Applied", "Advanced", "Mastering");
    private static final List<String> DEPARTMENTS = List.of(
            "Computer Science", "Business", "Design", "Languages", "Engineering", "Mathematics");
    /** Public sample videos (reused for every video lesson). */
    private static final List<String> VIDEOS = List.of(
            "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
            "https://www.w3schools.com/html/mov_bbb.mp4");

    public static final int MODULES_PER_COURSE = 5;
    public static final int LESSONS_PER_MODULE = 4;
    public static final int ASSIGNMENTS_PER_COURSE = 3;
    public static final int ENROLLMENTS_PER_STUDENT = 3;

    public byte[] generate(int studentCount, boolean includeInvalidRows) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(studentCount, includeInvalidRows, out);
        return out.toByteArray();
    }

    public void write(int studentCount, boolean includeInvalidRows, OutputStream out) throws IOException {
        Random random = new Random(SEED);
        int instructorCount = Math.max(3, studentCount / 100);
        int courseCount = Math.max(5, studentCount / 50);
        LocalDate today = AppTime.today();
        // The same seed produces the same names in every file, so the file with errors gets its own email
        // domain. Otherwise importing it and then the 10,000 file would reject the shared instructors.
        String domain = includeInvalidRows ? "errors.example.org" : "example.org";

        try (SXSSFWorkbook wb = new SXSSFWorkbook(500)) {
            // ---------------- Instructors
            Sheet instructors = sheet(wb, "Instructors", "ref", "firstName", "lastName", "email", "department");
            for (int i = 1; i <= instructorCount; i++) {
                String first = pick(random, FIRST_NAMES);
                String last = pick(random, LAST_NAMES);
                row(instructors, "I" + i, first, last,
                        (first + "." + last + ".i" + i + "@staff." + domain).toLowerCase(),
                        pick(random, DEPARTMENTS));
            }

            // ---------------- Students
            Sheet students = sheet(wb, "Students", "ref", "firstName", "lastName", "email", "dateOfBirth");
            for (int i = 1; i <= studentCount; i++) {
                String first = pick(random, FIRST_NAMES);
                String last = pick(random, LAST_NAMES);
                LocalDate dob = today.minusYears(18 + random.nextInt(15)).minusDays(random.nextInt(365));
                row(students, "S" + i, first, last,
                        (first.charAt(0) + "." + last + i + "@learn." + domain).toLowerCase(), dob.toString());
            }

            // ---------------- Courses, modules, lessons, assignments
            Sheet courses = sheet(wb, "Courses", "ref", "title", "description", "category", "instructorRef",
                    "startDate", "endDate");
            Sheet modules = sheet(wb, "Modules", "ref", "courseRef", "title", "orderIndex");
            Sheet lessons = sheet(wb, "Lessons", "ref", "moduleRef", "title", "type", "videoUrl", "content",
                    "durationMin", "orderIndex");
            Sheet assignments = sheet(wb, "Assignments", "ref", "courseRef", "title", "description", "deadline",
                    "maxPoints");
            LocalDate[][] courseDates = new LocalDate[courseCount + 1][];
            int moduleNo = 0;
            int lessonNo = 0;
            int assignmentNo = 0;
            for (int c = 1; c <= courseCount; c++) {
                int cat = random.nextInt(CATEGORIES.size());
                String topic = pick(random, TOPICS.get(cat));
                String title = pick(random, LEVELS) + " " + topic;
                LocalDate start = today.minusDays(random.nextInt(150)).plusDays(random.nextInt(30));
                LocalDate end = start.plusDays(90 + random.nextInt(60));
                courseDates[c] = new LocalDate[]{start, end};
                row(courses, "C" + c, title,
                        "A hands-on course about " + topic + " with videos, readings and graded assignments.",
                        CATEGORIES.get(cat), "I" + (1 + random.nextInt(instructorCount)),
                        start.toString(), end.toString());

                for (int m = 1; m <= MODULES_PER_COURSE; m++) {
                    String moduleRef = "M" + (++moduleNo);
                    row(modules, moduleRef, "C" + c, "Module " + m + ": " + topic + " part " + m, m);
                    for (int l = 1; l <= LESSONS_PER_MODULE; l++) {
                        String lessonRef = "L" + (++lessonNo);
                        boolean video = (l % 2 == 1);
                        row(lessons, lessonRef, moduleRef, "Lesson " + m + "." + l + " - " + topic,
                                video ? "VIDEO" : "TEXT",
                                video ? VIDEOS.get(lessonNo % VIDEOS.size()) : "",
                                video ? "" : "Reading for lesson " + m + "." + l + ": key ideas of " + topic
                                        + ", worked examples and a short summary.",
                                5 + random.nextInt(40), l);
                    }
                }
                long span = end.toEpochDay() - start.toEpochDay();
                for (int a = 1; a <= ASSIGNMENTS_PER_COURSE; a++) {
                    LocalDate deadlineDay = start.plusDays(span * a / (ASSIGNMENTS_PER_COURSE + 1));
                    row(assignments, "A" + (++assignmentNo), "C" + c, "Assignment " + a + ": " + topic,
                            "Submit your solution as text or a link to your repository.",
                            deadlineDay.atTime(23, 59).format(DATE_TIME), 50 + 25 * random.nextInt(3));
                }
            }

            // ---------------- Enrollments (each student in distinct random courses)
            Sheet enrollments = sheet(wb, "Enrollments", "studentRef", "courseRef", "enrolledAt");
            int perStudent = Math.min(ENROLLMENTS_PER_STUDENT, courseCount);
            for (int s = 1; s <= studentCount; s++) {
                Set<Integer> chosen = new HashSet<>();
                while (chosen.size() < perStudent) {
                    chosen.add(1 + random.nextInt(courseCount));
                }
                for (int c : chosen) {
                    LocalDate enrolled = courseDates[c][0].plusDays(random.nextInt(14));
                    if (enrolled.isAfter(today)) {
                        enrolled = today;
                    }
                    row(enrollments, "S" + s, "C" + c, enrolled.atTime(9 + random.nextInt(10), 0).format(DATE_TIME));
                }
            }

            if (includeInvalidRows) {
                addInvalidRows(instructors, students, courses, modules, lessons, assignments, enrollments, today);
            }
            wb.write(out);
            wb.dispose();
        }
    }

    /** Deliberately broken rows to demonstrate the importer's validation in the presentation. */
    private void addInvalidRows(Sheet instructors, Sheet students, Sheet courses, Sheet modules, Sheet lessons,
                                Sheet assignments, Sheet enrollments, LocalDate today) {
        row(students, "BAD1", "Anna", "Broken", "anna@@mail", "2001-04-01");                 // invalid email
        row(students, "BAD2", "Max", "Copy", "bad.copy@learn.errors.example.org", "2000-01-01");
        row(students, "BAD3", "Max", "Copy", "bad.copy@learn.errors.example.org", "2000-01-01"); // duplicate email
        row(students, "BAD4", "", "Nameless", "nameless@learn.errors.example.org", "2000-01-01"); // missing first name
        row(instructors, "BADI1", "Ida", "Future", "not-an-email", "Design");             // invalid email
        row(courses, "BADC1", "Time travel", "End before start", "Programming", "I1",
                today.toString(), today.minusDays(10).toString());                         // end before start
        row(courses, "BADC2", "Ghost course", "Unknown instructor", "Programming", "I99999",
                today.toString(), today.plusDays(30).toString());                          // unknown instructor
        row(modules, "BADM1", "C99999", "Orphan module", 1);                               // unknown course
        row(lessons, "BADL1", "M1", "Video without link", "VIDEO", "", "", 10, 99);        // missing video URL
        row(assignments, "BADA1", "C1", "Deadline far away", "Outside the course",
                today.plusYears(3).atTime(12, 0).format(DATE_TIME), 100);                  // deadline outside course
        row(assignments, "BADA2", "C1", "Zero points", "Invalid points",
                today.atTime(12, 0).format(DATE_TIME), 0);                                 // maxPoints = 0
        row(enrollments, "S999999", "C1", today.atTime(10, 0).format(DATE_TIME));          // unknown student
        row(enrollments, "S1", "C1", today.atTime(10, 0).format(DATE_TIME));               // maybe duplicate
    }

    // ------------------------------------------------------------------ helpers

    private static Sheet sheet(SXSSFWorkbook wb, String name, String... headers) {
        Sheet sheet = wb.createSheet(name);
        Row header = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }
        return sheet;
    }

    private static void row(Sheet sheet, Object... values) {
        Row row = sheet.createRow(sheet.getLastRowNum() + 1);
        for (int i = 0; i < values.length; i++) {
            Object v = values[i];
            if (v instanceof Number n) {
                row.createCell(i).setCellValue(n.doubleValue());
            } else if (v != null && !v.toString().isEmpty()) {
                row.createCell(i).setCellValue(v.toString());
            }
        }
    }

    private static <T> T pick(Random random, List<T> list) {
        return list.get(random.nextInt(list.size()));
    }

    /** Command line: writes the workbook to a file, e.g. "10000 ../data/elearning-data.xlsx --invalid". */
    public static void main(String[] args) throws IOException {
        int students = args.length > 0 ? Integer.parseInt(args[0]) : 10_000;
        Path target = Path.of(args.length > 1 ? args[1] : "../data/elearning-data.xlsx");
        boolean invalid = args.length > 2 && args[2].equals("--invalid");
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        try (OutputStream out = Files.newOutputStream(target)) {
            new SampleDataGenerator().write(students, invalid, out);
        }
        System.out.println("Wrote " + target.toAbsolutePath() + " with " + students + " students"
                + (invalid ? " and deliberately invalid rows" : ""));
    }
}
