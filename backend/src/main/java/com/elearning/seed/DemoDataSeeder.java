package com.elearning.seed;

import com.elearning.common.AppTime;
import com.elearning.model.Admin;
import com.elearning.model.Assignment;
import com.elearning.model.Course;
import com.elearning.model.CourseModule;
import com.elearning.model.Enrollment;
import com.elearning.model.Instructor;
import com.elearning.model.Lesson;
import com.elearning.model.LessonProgress;
import com.elearning.model.Student;
import com.elearning.model.Submission;
import com.elearning.model.TextLesson;
import com.elearning.model.User;
import com.elearning.model.VideoLesson;
import com.elearning.repository.UserRepository;
import com.elearning.service.CertificateService;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Creates demo accounts and courses with interesting state on the first start (empty database),
 * so the live demo can start immediately:
 *
 *  - student@elearning.test   : Java course almost finished (1 lesson left, 1 submission waiting for a grade)
 *  - student2@elearning.test  : late submission in Java, already has a certificate for Project Management
 *  - student3@elearning.test  : fresh account, enrolled nowhere
 *  - instructor@elearning.test: teaches Java, SQL and a course that has already ended
 *  - instructor2@elearning.test, admin@elearning.test
 *
 * All demo accounts use the password from app.demo-password (see application.properties / README).
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    // Public YouTube videos for the video lessons (the player embeds them; we only store the link)
    private static final String YT_JAVA_OVERVIEW = "https://www.youtube.com/watch?v=l9AzO1FMgM8";   // Fireship - Java in 100 Seconds
    private static final String YT_JAVA_CLASSES = "https://www.youtube.com/watch?v=8CMHkQjUNIk";    // Bill Barnum - Using Classes & Objects
    private static final String YT_JAVA_EXCEPTIONS = "https://www.youtube.com/watch?v=cqCiz2S6hXQ"; // Appficial - Try and Catch Blocks
    private static final String YT_SQL_KEYS = "https://www.youtube.com/watch?v=FCtGbrou5DM";        // minderchen - Tables, Primary and Foreign Keys
    private static final String YT_PM_PROJECT = "https://www.youtube.com/watch?v=crDkzthtsHA";      // Stuart Taylor - What is a Project?
    private static final String YT_HTML = "https://www.youtube.com/watch?v=ok-plXXHlWw";            // Fireship - HTML in 100 Seconds
    private static final String YT_JAVA_SETUP = "https://www.youtube.com/watch?v=esBc8rp7GFU";      // Code With Miracle - Set Up IntelliJ IDEA & JDK
    private static final String YT_JAVA_INHERITANCE = "https://www.youtube.com/watch?v=gc216ndOrb4"; // Bill Barnum - Inheritance and Polymorphism
    private static final String YT_JAVA_COLLECTIONS = "https://www.youtube.com/watch?v=wLNk2725t2g"; // Kavi Coder - List, Set, Map Explained
    private static final String YT_SQL_NORMALIZATION = "https://www.youtube.com/watch?v=FzVCGou8SMA"; // DbSchema - Learn Database Normalization Fast
    private static final String YT_SQL_JOINS = "https://www.youtube.com/watch?v=hi-t2RWw1BQ";       // JaneExplainsIT - SQL JOINs Explained
    private static final String YT_SQL_GROUP_BY = "https://www.youtube.com/watch?v=VQf0V6Wwbf4";    // Neso Academy - GROUP BY and HAVING
    private static final String YT_PM_SCRUM = "https://www.youtube.com/watch?v=9TycLR0TqFA";        // Uzility - Introduction to Scrum
    private static final String YT_CSS = "https://www.youtube.com/watch?v=OEV8gMkCHXQ";             // Fireship - CSS in 100 Seconds
    private static final String YT_PY_OVERVIEW = "https://www.youtube.com/watch?v=x7X9w_GIm1s";     // Fireship - Python in 100 Seconds
    private static final String YT_PY_VARIABLES = "https://www.youtube.com/watch?v=PQWcz5q8xCY";    // LetsProblemTheSolve - Variables, Data Types
    private static final String YT_PY_LOOPS = "https://www.youtube.com/watch?v=6iF8Xb7Z3wQ";        // Corey Schafer - Loops and Iterations
    private static final String YT_PY_FUNCTIONS = "https://www.youtube.com/watch?v=0d4KCjn_8yk";    // Tech With Nanor - Python Functions
    private static final String YT_PY_LISTS = "https://www.youtube.com/watch?v=RQdpQHhc9oY";        // TechNut - Lists and Dictionaries

    private final boolean enabled;
    private final String demoPassword;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager em;
    private final TransactionTemplate tx;
    private final CertificateService certificateService;

    public DemoDataSeeder(@Value("${app.seed-demo:true}") boolean enabled,
                          @Value("${app.demo-password}") String demoPassword,
                          UserRepository users, PasswordEncoder passwordEncoder, EntityManager em,
                          TransactionTemplate tx, CertificateService certificateService) {
        this.enabled = enabled;
        this.demoPassword = demoPassword;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.em = em;
        this.tx = tx;
        this.certificateService = certificateService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        tx.executeWithoutResult(status -> seed());
        log.info("Demo data created. Log in with e.g. student@elearning.test (password: see app.demo-password)");
    }

    private void seed() {
        LocalDate today = AppTime.today();

        Admin admin = account(new Admin("Ada", "Admin", "admin@elearning.test"));
        Instructor laura = account(new Instructor("Laura", "Weber", "instructor@elearning.test", "Computer Science"));
        Instructor marco = account(new Instructor("Marco", "Rossi", "instructor2@elearning.test", "Business"));
        Student mia = account(new Student("Mia", "Schneider", "student@elearning.test", LocalDate.of(2003, 5, 14)));
        Student arjun = account(new Student("Arjun", "Mehta", "student2@elearning.test", LocalDate.of(2001, 11, 2)));
        account(new Student("Lena", "Hoffmann", "student3@elearning.test", LocalDate.of(2004, 2, 23)));

        // ---------------------------------------------------------------- Java course (main demo course)
        Course java = course("Java Programming Fundamentals",
                "Learn the core of Java: classes, inheritance, collections and exceptions. "
                        + "Watch short videos, read the notes and hand in two small programming assignments.",
                "Programming", laura, today.minusDays(30), today.plusDays(60));
        CourseModule j1 = module(java, "Getting started");
        Lesson j11 = lesson(j1, new VideoLesson("Welcome and course overview", 3, YT_JAVA_OVERVIEW));
        Lesson j12 = lesson(j1, new TextLesson("Installing the JDK and IntelliJ", 10, reading("java-setup")));
        Lesson j13 = lesson(j1, new VideoLesson("Setting up IntelliJ step by step", 5, YT_JAVA_SETUP));
        CourseModule j2 = module(java, "Object-oriented programming");
        Lesson j21 = lesson(j2, new VideoLesson("Classes and objects", 6, YT_JAVA_CLASSES));
        Lesson j22 = lesson(j2, new TextLesson("Inheritance and polymorphism", 15, reading("java-inheritance")));
        Lesson j23 = lesson(j2, new VideoLesson("Inheritance and polymorphism in code", 31, YT_JAVA_INHERITANCE));
        CourseModule j3 = module(java, "Collections and exceptions");
        Lesson j31 = lesson(j3, new TextLesson("Lists, sets and maps", 15, reading("java-collections")));
        Lesson j33 = lesson(j3, new VideoLesson("List, Set and Map in practice", 11, YT_JAVA_COLLECTIONS));
        Lesson j32 = lesson(j3, new VideoLesson("Handling exceptions", 5, YT_JAVA_EXCEPTIONS));
        Assignment ja1 = assignment(java, "Bank account class",
                "Write a BankAccount class with deposit and withdraw. Withdrawing more than the balance must throw an exception.",
                today.minusDays(5), 100);
        Assignment ja2 = assignment(java, "Library with inheritance",
                "Model Book and Ebook (subclass) and print a sorted list of titles.", today.plusDays(20), 100);

        // ---------------------------------------------------------------- SQL course
        Course sql = course("Databases and SQL",
                "Relational modelling, SELECT with joins, grouping and indexes, practised on a real PostgreSQL database.",
                "Data Science", laura, today.minusDays(20), today.plusDays(70));
        CourseModule s1 = module(sql, "Relational basics");
        Lesson s11 = lesson(s1, new VideoLesson("Tables, keys and relations", 15, YT_SQL_KEYS));
        lesson(s1, new TextLesson("Normal forms in short", 12, reading("sql-normal-forms")));
        lesson(s1, new VideoLesson("Normalization walkthrough", 4, YT_SQL_NORMALIZATION));
        CourseModule s2 = module(sql, "Querying");
        lesson(s2, new TextLesson("JOIN, GROUP BY and HAVING", 20, reading("sql-joins")));
        lesson(s2, new VideoLesson("JOIN types visualised", 7, YT_SQL_JOINS));
        lesson(s2, new VideoLesson("GROUP BY and HAVING by example", 8, YT_SQL_GROUP_BY));
        assignment(sql, "Design a schema", "Draw an E/R diagram for a small library and write the CREATE TABLE statements.",
                today.plusDays(25), 50);

        // ---------------------------------------------------------------- Business course (other instructor)
        Course pm = course("Project Management Essentials",
                "Plan, run and close projects: scope, schedule, risks and agile methods.",
                "Business", marco, today.minusDays(40), today.plusDays(30));
        CourseModule p1 = module(pm, "Planning");
        Lesson p11 = lesson(p1, new VideoLesson("What is a project?", 5, YT_PM_PROJECT));
        Lesson p12 = lesson(p1, new TextLesson("Scrum in five minutes", 8, reading("pm-scrum")));
        Lesson p13 = lesson(p1, new VideoLesson("Scrum explained", 8, YT_PM_SCRUM));
        Assignment pa1 = assignment(pm, "Project charter", "Write a one-page charter for a project of your choice.",
                today.minusDays(10), 20);

        // ---------------------------------------------------------------- A course that has already ended
        Course web = course("Web Basics: HTML and CSS",
                "Build and style your first web page. This course has ended - enrollment is closed.",
                "Programming", laura, today.minusDays(120), today.minusDays(10));
        CourseModule w1 = module(web, "HTML");
        lesson(w1, new VideoLesson("HTML in 100 seconds", 3, YT_HTML));
        lesson(w1, new TextLesson("Your first HTML page", 10, reading("web-first-page")));
        CourseModule w2 = module(web, "CSS");
        lesson(w2, new VideoLesson("CSS in 100 seconds", 3, YT_CSS));
        lesson(w2, new TextLesson("Selectors and the box model", 10, reading("web-css-box-model")));

        // ---------------------------------------------------------------- Python course (new, nobody enrolled yet)
        Course python = course("Python for Beginners",
                "Write your first Python programs: variables, loops, functions, lists and dictionaries. "
                        + "Every topic has a short video and a reading.",
                "Programming", laura, today.minusDays(7), today.plusDays(80));
        CourseModule py1 = module(python, "First steps");
        lesson(py1, new VideoLesson("Python in 100 seconds", 3, YT_PY_OVERVIEW));
        lesson(py1, new TextLesson("Variables and data types", 10, reading("py-variables")));
        lesson(py1, new VideoLesson("Variables and data types explained", 14, YT_PY_VARIABLES));
        CourseModule py2 = module(python, "Control flow");
        lesson(py2, new TextLesson("Loops", 10, reading("py-loops")));
        lesson(py2, new VideoLesson("For and while loops", 11, YT_PY_LOOPS));
        CourseModule py3 = module(python, "Functions and collections");
        lesson(py3, new TextLesson("Functions", 10, reading("py-functions")));
        lesson(py3, new VideoLesson("Writing your own functions", 10, YT_PY_FUNCTIONS));
        lesson(py3, new TextLesson("Lists and dictionaries", 12, reading("py-lists-dicts")));
        lesson(py3, new VideoLesson("Lists and dictionaries in practice", 11, YT_PY_LISTS));
        assignment(python, "Word counter",
                "Write a function that takes a text and returns a dictionary with how often each word appears.",
                today.plusDays(30), 50);

        em.flush();

        // ---------------------------------------------------------------- Activity
        Instant now = Instant.now();
        // Mia: Java almost finished - every lesson except the last, assignment 1 passed, assignment 2 waiting
        em.persist(new Enrollment(mia, java, at(today.minusDays(28))));
        for (Lesson l : List.of(j11, j12, j13, j21, j22, j23, j31, j33)) {
            em.persist(new LessonProgress(mia, l, now.minusSeconds(86_400L * 3)));
        }
        Submission miaA1 = new Submission(ja1, mia, "public class BankAccount { /* deposit, withdraw, "
                + "throws InsufficientFundsException */ }", at(today.minusDays(7)));
        miaA1.grade(85, "Clean code and good exception handling.");
        em.persist(miaA1);
        em.persist(new Submission(ja2, mia, "https://github.com/example/library-inheritance", now.minusSeconds(3_600)));
        // Mia: SQL just started
        em.persist(new Enrollment(mia, sql, at(today.minusDays(10))));
        em.persist(new LessonProgress(mia, s11, now.minusSeconds(86_400L)));

        // Arjun: late submission in Java (deadline was 5 days ago, submitted 2 days ago)
        em.persist(new Enrollment(arjun, java, at(today.minusDays(25))));
        em.persist(new LessonProgress(arjun, j11, now.minusSeconds(86_400L * 10)));
        em.persist(new Submission(ja1, arjun, "class BankAccount { double balance; }", at(today.minusDays(2))));
        // Arjun: finished Project Management -> certificate
        em.persist(new Enrollment(arjun, pm, at(today.minusDays(35))));
        em.persist(new LessonProgress(arjun, p11, now.minusSeconds(86_400L * 20)));
        em.persist(new LessonProgress(arjun, p12, now.minusSeconds(86_400L * 19)));
        em.persist(new LessonProgress(arjun, p13, now.minusSeconds(86_400L * 18)));
        Submission arjunPa1 = new Submission(pa1, arjun, "Charter: campus app for room booking ...",
                at(today.minusDays(12)));
        arjunPa1.grade(18, "Very clear scope.");
        em.persist(arjunPa1);
        em.flush();
        certificateService.checkAndIssue(arjun.getId(), pm.getId());

        log.info("Seeded admin {}, instructors {} / {}", admin.getEmail(), laura.getEmail(), marco.getEmail());
    }

    // ---------------------------------------------------------------- helpers

    /** Reading text for a TEXT lesson, from src/main/resources/seed/readings/{name}.md */
    private static String reading(String name) {
        try (InputStream in = new ClassPathResource("seed/readings/" + name + ".md").getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            throw new UncheckedIOException("Missing demo reading: " + name, e);
        }
    }

    private <T extends User> T account(T user) {
        user.setPasswordHash(passwordEncoder.encode(demoPassword));
        em.persist(user);
        return user;
    }

    private Course course(String title, String description, String category, Instructor instructor,
                          LocalDate start, LocalDate end) {
        Course course = new Course(title, description, category, instructor, start, end, 50);
        em.persist(course);
        return course;
    }

    private CourseModule module(Course course, String title) {
        CourseModule module = course.addModule(title);
        em.persist(module);
        return module;
    }

    private Lesson lesson(CourseModule module, Lesson lesson) {
        module.addLesson(lesson);
        em.persist(lesson);
        return lesson;
    }

    private Assignment assignment(Course course, String title, String description, LocalDate deadlineDay,
                                  int maxPoints) {
        Assignment assignment = course.addAssignment(title, description, at(deadlineDay), maxPoints);
        em.persist(assignment);
        return assignment;
    }

    /** 23:59 German time on that day (used for deadlines and demo timestamps). */
    private static Instant at(LocalDate day) {
        return day.atTime(23, 59).atZone(AppTime.ZONE).toInstant();
    }
}
