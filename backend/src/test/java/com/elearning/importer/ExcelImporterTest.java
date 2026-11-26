package com.elearning.importer;

import com.elearning.importer.ImportRows.ImportPlan;
import com.elearning.importer.ImportRows.RowError;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Generates a workbook in memory and checks that the importer accepts good rows and rejects bad ones. */
class ExcelImporterTest {

    @Test
    void validWorkbookImportsEverything() throws Exception {
        byte[] file = new SampleDataGenerator().generate(200, false);
        ImportPlan plan = new ExcelImporter().read(new ByteArrayInputStream(file), Set.of());

        assertEquals(0, plan.errors.size(), () -> plan.errors.toString());
        assertEquals(200, plan.students.size());
        assertEquals(5, plan.courses.size());   // max(5, 200 / 50)
        assertEquals(5 * SampleDataGenerator.MODULES_PER_COURSE, plan.modules.size());
        assertEquals(5 * SampleDataGenerator.MODULES_PER_COURSE * SampleDataGenerator.LESSONS_PER_MODULE,
                plan.lessons.size());
        assertEquals(200 * SampleDataGenerator.ENROLLMENTS_PER_STUDENT, plan.enrollments.size());
    }

    @Test
    void invalidRowsAreRejectedWithReasons() throws Exception {
        byte[] file = new SampleDataGenerator().generate(100, true);
        ImportPlan plan = new ExcelImporter().read(new ByteArrayInputStream(file), Set.of());

        assertHasError(plan, "Students", "invalid email 'anna@@mail'");
        assertHasError(plan, "Students", "already exists");
        assertHasError(plan, "Students", "firstName is empty");
        assertHasError(plan, "Instructors", "invalid email");
        assertHasError(plan, "Courses", "is before startDate");
        assertHasError(plan, "Courses", "unknown or rejected instructorRef");
        assertHasError(plan, "Modules", "unknown or rejected courseRef");
        assertHasError(plan, "Lessons", "needs a videoUrl");
        assertHasError(plan, "Assignments", "outside the course dates");
        assertHasError(plan, "Assignments", "maxPoints must be between");
        assertHasError(plan, "Enrollments", "unknown or rejected studentRef");
        assertEquals(101, plan.students.size(), "100 generated + 1 valid extra row");
    }

    @Test
    void emailsAlreadyInTheDatabaseAreRejected() throws Exception {
        byte[] file = new SampleDataGenerator().generate(20, false);
        ImportPlan first = new ExcelImporter().read(new ByteArrayInputStream(file), Set.of());
        String existing = first.students.get(0).email();

        ImportPlan second = new ExcelImporter().read(new ByteArrayInputStream(file), Set.of(existing));
        assertEquals(19, second.students.size());
        assertHasError(second, "Students", "already exists");
    }

    /** The demo imports the file with errors and then the big file, so the two must not share any email. */
    @Test
    void fileWithErrorsSharesNoEmailsWithNormalFile() throws Exception {
        ImportPlan normal = new ExcelImporter().read(
                new ByteArrayInputStream(new SampleDataGenerator().generate(1000, false)), Set.of());
        ImportPlan withErrors = new ExcelImporter().read(
                new ByteArrayInputStream(new SampleDataGenerator().generate(200, true)), Set.of());

        Set<String> emails = new java.util.HashSet<>();
        normal.students.forEach(s -> emails.add(s.email()));
        normal.instructors.forEach(i -> emails.add(i.email()));
        withErrors.students.forEach(s -> assertTrue(!emails.contains(s.email()), "shared email " + s.email()));
        withErrors.instructors.forEach(i -> assertTrue(!emails.contains(i.email()), "shared email " + i.email()));
    }

    private static void assertHasError(ImportPlan plan, String sheet, String messagePart) {
        boolean found = false;
        for (RowError e : plan.errors) {
            if (e.sheet().equals(sheet) && e.message().contains(messagePart)) {
                found = true;
                break;
            }
        }
        assertTrue(found, "expected an error in " + sheet + " containing '" + messagePart + "' but got " + plan.errors);
    }
}
