package com.elearning.importer;

import com.elearning.common.AppTime;
import com.elearning.common.Validate;
import com.elearning.importer.ImportRows.AssignmentRow;
import com.elearning.importer.ImportRows.CourseRow;
import com.elearning.importer.ImportRows.EnrollmentRow;
import com.elearning.importer.ImportRows.ImportPlan;
import com.elearning.importer.ImportRows.InstructorRow;
import com.elearning.importer.ImportRows.LessonRow;
import com.elearning.importer.ImportRows.ModuleRow;
import com.elearning.importer.ImportRows.RowError;
import com.elearning.importer.ImportRows.StudentRow;
import com.elearning.model.LessonType;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the Excel workbook with Apache POI and validates every row.
 *
 * One sheet per table: Instructors, Students, Courses, Modules, Lessons, Assignments, Enrollments.
 * The first row of each sheet holds the column names. Each valid row becomes a plain record in the
 * {@link ImportPlan}; each invalid row is reported with sheet, row number and reason. Rows that refer
 * to a rejected or unknown row (e.g. a module of an unknown course) are rejected as well.
 *
 * This class does not touch the database, so it can be unit tested with an in-memory workbook.
 */
public class ExcelImporter {

    public static final String[] SHEETS =
            {"Instructors", "Students", "Courses", "Modules", "Lessons", "Assignments", "Enrollments"};

    private static final DateTimeFormatter SPACE_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DataFormatter formatter = new DataFormatter(Locale.ROOT);

    /** Thrown internally for one bad row; caught and turned into a RowError. */
    private static final class RowProblem extends RuntimeException {
        RowProblem(String message) {
            super(message);
        }
    }

    public ImportPlan read(InputStream excel, Set<String> existingEmails) throws IOException {
        ImportPlan plan = new ImportPlan();
        try (Workbook workbook = WorkbookFactory.create(excel)) {
            Set<String> emails = new HashSet<>(existingEmails);
            Map<String, InstructorRow> instructors = new HashMap<>();
            Map<String, StudentRow> students = new HashMap<>();
            Map<String, CourseRow> courses = new HashMap<>();
            Map<String, ModuleRow> modules = new HashMap<>();
            Set<String> lessonRefs = new HashSet<>();
            Set<String> assignmentRefs = new HashSet<>();
            Set<String> enrollmentKeys = new HashSet<>();

            forEachRow(workbook, "Instructors", plan, new String[]{"ref", "firstName", "lastName", "email"}, (r, c) -> {
                String ref = uniqueRef(text(r, c, "ref"), instructors.keySet());
                String first = required(r, c, "firstName", 100);
                String last = required(r, c, "lastName", 100);
                String department = optional(r, c, "department", 100);
                String email = newEmail(text(r, c, "email"), emails);   // last: only reserve emails of valid rows
                InstructorRow row = new InstructorRow(ref, first, last, email, department);
                instructors.put(ref, row);
                plan.instructors.add(row);
            });

            forEachRow(workbook, "Students", plan, new String[]{"ref", "firstName", "lastName", "email"}, (r, c) -> {
                String ref = uniqueRef(text(r, c, "ref"), students.keySet());
                String first = required(r, c, "firstName", 100);
                String last = required(r, c, "lastName", 100);
                LocalDate dob = date(r, c, "dateOfBirth");
                if (dob != null && !dob.isBefore(AppTime.today())) {
                    throw new RowProblem("dateOfBirth must be in the past");
                }
                String email = newEmail(text(r, c, "email"), emails);   // last: only reserve emails of valid rows
                StudentRow row = new StudentRow(ref, first, last, email, dob);
                students.put(ref, row);
                plan.students.add(row);
            });

            forEachRow(workbook, "Courses", plan,
                    new String[]{"ref", "title", "category", "instructorRef", "startDate", "endDate"}, (r, c) -> {
                String ref = uniqueRef(text(r, c, "ref"), courses.keySet());
                String instructorRef = text(r, c, "instructorRef");
                if (!instructors.containsKey(instructorRef)) {
                    throw new RowProblem("unknown or rejected instructorRef '" + instructorRef + "'");
                }
                LocalDate start = requiredDate(r, c, "startDate");
                LocalDate end = requiredDate(r, c, "endDate");
                if (end.isBefore(start)) {
                    throw new RowProblem("endDate " + end + " is before startDate " + start);
                }
                CourseRow row = new CourseRow(ref, required(r, c, "title", 200), optional(r, c, "description", 5000),
                        required(r, c, "category", 80), instructorRef, start, end);
                courses.put(ref, row);
                plan.courses.add(row);
            });

            forEachRow(workbook, "Modules", plan, new String[]{"ref", "courseRef", "title", "orderIndex"}, (r, c) -> {
                String ref = uniqueRef(text(r, c, "ref"), modules.keySet());
                String courseRef = text(r, c, "courseRef");
                if (!courses.containsKey(courseRef)) {
                    throw new RowProblem("unknown or rejected courseRef '" + courseRef + "'");
                }
                ModuleRow row = new ModuleRow(ref, courseRef, required(r, c, "title", 200),
                        positiveInt(r, c, "orderIndex", 1000));
                modules.put(ref, row);
                plan.modules.add(row);
            });

            forEachRow(workbook, "Lessons", plan,
                    new String[]{"ref", "moduleRef", "title", "type", "durationMin", "orderIndex"}, (r, c) -> {
                String ref = uniqueRef(text(r, c, "ref"), lessonRefs);
                String moduleRef = text(r, c, "moduleRef");
                if (!modules.containsKey(moduleRef)) {
                    throw new RowProblem("unknown or rejected moduleRef '" + moduleRef + "'");
                }
                LessonType type = lessonType(text(r, c, "type"));
                String videoUrl = optional(r, c, "videoUrl", 2000);
                String content = optional(r, c, "content", 50_000);
                if (type == LessonType.VIDEO && !isHttpUrl(videoUrl)) {
                    throw new RowProblem("VIDEO lesson needs a videoUrl starting with http(s)://");
                }
                if (type == LessonType.TEXT && (content == null || content.length() < 20)) {
                    throw new RowProblem("TEXT lesson needs content with at least 20 characters");
                }
                lessonRefs.add(ref);
                plan.lessons.add(new LessonRow(ref, moduleRef, required(r, c, "title", 200), type, videoUrl,
                        content, positiveInt(r, c, "durationMin", 600), positiveInt(r, c, "orderIndex", 1000)));
            });

            forEachRow(workbook, "Assignments", plan,
                    new String[]{"ref", "courseRef", "title", "deadline", "maxPoints"}, (r, c) -> {
                String ref = uniqueRef(text(r, c, "ref"), assignmentRefs);
                String courseRef = text(r, c, "courseRef");
                CourseRow course = courses.get(courseRef);
                if (course == null) {
                    throw new RowProblem("unknown or rejected courseRef '" + courseRef + "'");
                }
                Instant deadline = requiredDateTime(r, c, "deadline");
                LocalDate day = AppTime.toDate(deadline);
                if (day.isBefore(course.startDate()) || day.isAfter(course.endDate())) {
                    throw new RowProblem("deadline " + day + " is outside the course dates "
                            + course.startDate() + " - " + course.endDate());
                }
                assignmentRefs.add(ref);
                plan.assignments.add(new AssignmentRow(ref, courseRef, required(r, c, "title", 200),
                        optional(r, c, "description", 5000), deadline, positiveInt(r, c, "maxPoints", 1000)));
            });

            forEachRow(workbook, "Enrollments", plan, new String[]{"studentRef", "courseRef"}, (r, c) -> {
                String studentRef = text(r, c, "studentRef");
                String courseRef = text(r, c, "courseRef");
                if (!students.containsKey(studentRef)) {
                    throw new RowProblem("unknown or rejected studentRef '" + studentRef + "'");
                }
                if (!courses.containsKey(courseRef)) {
                    throw new RowProblem("unknown or rejected courseRef '" + courseRef + "'");
                }
                if (!enrollmentKeys.add(studentRef + "|" + courseRef)) {
                    throw new RowProblem("student " + studentRef + " is already enrolled in course " + courseRef);
                }
                Instant enrolledAt = dateTime(r, c, "enrolledAt");
                plan.enrollments.add(new EnrollmentRow(studentRef, courseRef,
                        enrolledAt == null ? Instant.now() : enrolledAt));
            });
        } catch (org.apache.poi.EmptyFileException | org.apache.poi.openxml4j.exceptions.NotOfficeXmlFileException e) {
            throw new IOException("The file is not a valid Excel (.xlsx) workbook", e);
        }
        return plan;
    }

    // ------------------------------------------------------------------ sheet loop

    @FunctionalInterface
    private interface RowHandler {
        void handle(Row row, Map<String, Integer> columns);
    }

    private void forEachRow(Workbook workbook, String sheetName, ImportPlan plan, String[] requiredColumns,
                            RowHandler handler) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            return;   // sheets are optional, e.g. a file with only students
        }
        Row header = sheet.getRow(sheet.getFirstRowNum());
        if (header == null) {
            return;
        }
        Map<String, Integer> columns = new HashMap<>();
        for (Cell cell : header) {
            String name = formatter.formatCellValue(cell).trim();
            if (!name.isEmpty()) {
                columns.put(name.toLowerCase(Locale.ROOT), cell.getColumnIndex());
            }
        }
        for (String required : requiredColumns) {
            if (!columns.containsKey(required.toLowerCase(Locale.ROOT))) {
                plan.errors.add(new RowError(sheetName, 1, "missing column '" + required + "' - sheet skipped"));
                return;
            }
        }
        for (int i = header.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || isEmpty(row)) {
                continue;
            }
            plan.rowsRead++;
            try {
                handler.handle(row, columns);
            } catch (RowProblem | com.elearning.exception.ValidationException e) {
                plan.errors.add(new RowError(sheetName, i + 1, e.getMessage()));
            }
        }
    }

    private boolean isEmpty(Row row) {
        for (Cell cell : row) {
            if (cell.getCellType() != CellType.BLANK && !formatter.formatCellValue(cell).isBlank()) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ cell readers + checks

    private Cell cell(Row row, Map<String, Integer> columns, String name) {
        Integer index = columns.get(name.toLowerCase(Locale.ROOT));
        return index == null ? null : row.getCell(index);
    }

    private String text(Row row, Map<String, Integer> columns, String name) {
        Cell cell = cell(row, columns, name);
        if (cell == null) {
            return null;
        }
        String value = formatter.formatCellValue(cell).trim();
        return value.isEmpty() ? null : value;
    }

    private String required(Row row, Map<String, Integer> columns, String name, int max) {
        String value = text(row, columns, name);
        if (value == null) {
            throw new RowProblem(name + " is empty");
        }
        if (value.length() > max) {
            throw new RowProblem(name + " is longer than " + max + " characters");
        }
        return value;
    }

    private String optional(Row row, Map<String, Integer> columns, String name, int max) {
        String value = text(row, columns, name);
        if (value != null && value.length() > max) {
            throw new RowProblem(name + " is longer than " + max + " characters");
        }
        return value;
    }

    private String uniqueRef(String ref, Set<String> seen) {
        if (ref == null) {
            throw new RowProblem("ref is empty");
        }
        if (seen.contains(ref)) {
            throw new RowProblem("duplicate ref '" + ref + "'");
        }
        return ref;
    }

    private String newEmail(String raw, Set<String> emails) {
        if (raw == null || !Validate.isValidEmail(raw)) {
            throw new RowProblem("invalid email '" + (raw == null ? "" : raw) + "'");
        }
        String email = raw.trim().toLowerCase(Locale.ROOT);
        if (!emails.add(email)) {
            throw new RowProblem("email '" + email + "' already exists");
        }
        return email;
    }

    private int positiveInt(Row row, Map<String, Integer> columns, String name, int max) {
        Cell cell = cell(row, columns, name);
        int value;
        try {
            if (cell != null && cell.getCellType() == CellType.NUMERIC) {
                value = (int) cell.getNumericCellValue();
            } else {
                String raw = text(row, columns, name);
                if (raw == null) {
                    throw new RowProblem(name + " is empty");
                }
                value = Integer.parseInt(raw);
            }
        } catch (NumberFormatException e) {
            throw new RowProblem(name + " is not a whole number");
        }
        if (value < 1 || value > max) {
            throw new RowProblem(name + " must be between 1 and " + max);
        }
        return value;
    }

    private LessonType lessonType(String raw) {
        try {
            return LessonType.valueOf(raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new RowProblem("type must be VIDEO or TEXT");
        }
    }

    private LocalDate date(Row row, Map<String, Integer> columns, String name) {
        Cell cell = cell(row, columns, name);
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        String raw = text(row, columns, name);
        if (raw == null) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            throw new RowProblem(name + " '" + raw + "' is not a date (use yyyy-MM-dd)");
        }
    }

    private LocalDate requiredDate(Row row, Map<String, Integer> columns, String name) {
        LocalDate value = date(row, columns, name);
        if (value == null) {
            throw new RowProblem(name + " is empty");
        }
        return value;
    }

    /** Date-times in the sheet have no zone; they are interpreted as German time. A plain date means 23:59. */
    private Instant dateTime(Row row, Map<String, Integer> columns, String name) {
        Cell cell = cell(row, columns, name);
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().atZone(AppTime.ZONE).toInstant();
        }
        String raw = text(row, columns, name);
        if (raw == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw).atZone(AppTime.ZONE).toInstant();
        } catch (DateTimeParseException ignored) {
            // try the next format
        }
        try {
            return LocalDateTime.parse(raw, SPACE_DATE_TIME).atZone(AppTime.ZONE).toInstant();
        } catch (DateTimeParseException ignored) {
            // try the next format
        }
        try {
            return LocalDate.parse(raw).atTime(LocalTime.of(23, 59)).atZone(AppTime.ZONE).toInstant();
        } catch (DateTimeParseException e) {
            throw new RowProblem(name + " '" + raw + "' is not a date-time (use yyyy-MM-dd HH:mm)");
        }
    }

    private Instant requiredDateTime(Row row, Map<String, Integer> columns, String name) {
        Instant value = dateTime(row, columns, name);
        if (value == null) {
            throw new RowProblem(name + " is empty");
        }
        return value;
    }

    private static boolean isHttpUrl(String value) {
        if (value == null) {
            return false;
        }
        try {
            URI uri = new URI(value.trim());
            return uri.getHost() != null && uri.getScheme() != null
                    && (uri.getScheme().equalsIgnoreCase("http") || uri.getScheme().equalsIgnoreCase("https"));
        } catch (Exception e) {
            return false;
        }
    }
}
