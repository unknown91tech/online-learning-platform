package com.elearning.importer;

import com.elearning.exception.ValidationException;
import com.elearning.importer.ImportRows.AssignmentRow;
import com.elearning.importer.ImportRows.CourseRow;
import com.elearning.importer.ImportRows.EnrollmentRow;
import com.elearning.importer.ImportRows.ImportPlan;
import com.elearning.importer.ImportRows.InstructorRow;
import com.elearning.importer.ImportRows.LessonRow;
import com.elearning.importer.ImportRows.ModuleRow;
import com.elearning.importer.ImportRows.RowError;
import com.elearning.importer.ImportRows.StudentRow;
import com.elearning.model.Course;
import com.elearning.model.CourseModule;
import com.elearning.model.Enrollment;
import com.elearning.model.Instructor;
import com.elearning.model.Lesson;
import com.elearning.model.Student;
import com.elearning.model.TextLesson;
import com.elearning.model.VideoLesson;
import com.elearning.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Excel import: read + validate (ExcelImporter), then save all valid rows in ONE transaction.
 * If anything fails while saving, nothing is saved (no half-imported database).
 *
 * Speed: ids come from sequences with INCREMENT BY 50, so Hibernate assigns ids in memory and sends
 * the INSERTs in JDBC batches of 500 (see application.properties) instead of one round trip per row.
 */
@Service
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);
    private static final int MAX_ERRORS_IN_REPORT = 300;

    public record ImportReport(int rowsRead, Map<String, Integer> imported, int rejected, List<RowError> errors,
                               boolean errorsTruncated, long durationMs) {
    }

    private final UserRepository users;
    private final EntityManager em;

    public ImportService(UserRepository users, EntityManager em) {
        this.users = users;
        this.em = em;
    }

    @Transactional
    public ImportReport importWorkbook(InputStream excel) {
        long start = System.currentTimeMillis();
        ImportPlan plan;
        try {
            plan = new ExcelImporter().read(excel, new HashSet<>(users.findAllEmails()));
        } catch (IOException e) {
            throw new ValidationException(e.getMessage());
        }

        Map<String, Instructor> instructors = new HashMap<>();
        for (InstructorRow r : plan.instructors) {
            Instructor instructor = new Instructor(r.firstName(), r.lastName(), r.email(), r.department());
            em.persist(instructor);               // no password: imported accounts are "not activated"
            instructors.put(r.ref(), instructor);
        }

        Map<String, Student> students = new HashMap<>();
        for (StudentRow r : plan.students) {
            Student student = new Student(r.firstName(), r.lastName(), r.email(), r.dateOfBirth());
            em.persist(student);
            students.put(r.ref(), student);
        }

        Map<String, Course> courses = new HashMap<>();
        for (CourseRow r : plan.courses) {
            Course course = new Course(r.title(), r.description(), r.category(), instructors.get(r.instructorRef()),
                    r.startDate(), r.endDate(), 50);
            em.persist(course);
            courses.put(r.ref(), course);
        }

        // Modules and lessons are added in the order given by "orderIndex" in the sheet.
        Map<String, CourseModule> modules = new HashMap<>();
        plan.modules.stream()
                .sorted(Comparator.comparing(ModuleRow::courseRef).thenComparingInt(ModuleRow::orderIndex))
                .forEach(r -> {
                    CourseModule module = courses.get(r.courseRef()).addModule(r.title());
                    em.persist(module);
                    modules.put(r.ref(), module);
                });

        int lessonCount = 0;
        for (LessonRow r : plan.lessons.stream()
                .sorted(Comparator.comparing(LessonRow::moduleRef).thenComparingInt(LessonRow::orderIndex))
                .toList()) {
            Lesson lesson = switch (r.type()) {
                case VIDEO -> new VideoLesson(r.title(), r.durationMin(), r.videoUrl());
                case TEXT -> new TextLesson(r.title(), r.durationMin(), r.content());
            };
            modules.get(r.moduleRef()).addLesson(lesson);
            em.persist(lesson);
            lessonCount++;
        }

        for (AssignmentRow r : plan.assignments) {
            em.persist(courses.get(r.courseRef()).addAssignment(r.title(), r.description(), r.deadline(), r.maxPoints()));
        }

        for (EnrollmentRow r : plan.enrollments) {
            em.persist(new Enrollment(students.get(r.studentRef()), courses.get(r.courseRef()), r.enrolledAt()));
        }

        em.flush();

        Map<String, Integer> imported = new LinkedHashMap<>();
        imported.put("Instructors", plan.instructors.size());
        imported.put("Students", plan.students.size());
        imported.put("Courses", plan.courses.size());
        imported.put("Modules", plan.modules.size());
        imported.put("Lessons", lessonCount);
        imported.put("Assignments", plan.assignments.size());
        imported.put("Enrollments", plan.enrollments.size());

        List<RowError> errors = plan.errors.size() > MAX_ERRORS_IN_REPORT
                ? plan.errors.subList(0, MAX_ERRORS_IN_REPORT)
                : plan.errors;
        long duration = System.currentTimeMillis() - start;
        log.info("Excel import: {} rows read, {} imported, {} rejected in {} ms",
                plan.rowsRead, imported, plan.errors.size(), duration);
        return new ImportReport(plan.rowsRead, imported, plan.errors.size(), List.copyOf(errors),
                plan.errors.size() > MAX_ERRORS_IN_REPORT, duration);
    }
}
