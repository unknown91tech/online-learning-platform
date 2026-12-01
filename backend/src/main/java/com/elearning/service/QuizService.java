package com.elearning.service;

import com.elearning.ai.AiResponseException;
import com.elearning.ai.GeneratedQuiz;
import com.elearning.ai.QuizGenerator;
import com.elearning.ai.QuizValidator;
import com.elearning.exception.NotFoundException;
import com.elearning.exception.ServiceUnavailableException;
import com.elearning.exception.ValidationException;
import com.elearning.model.Lesson;
import com.elearning.model.LessonType;
import com.elearning.repository.LessonRepository;
import com.elearning.security.CurrentUser;
import com.elearning.web.dto.QuizDtos.QuizDto;
import com.elearning.web.dto.QuizDtos.QuizResultDto;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * AI practice quizzes for enrolled students.
 *
 * 1. Same access rule as completing a lesson: only students enrolled in the course (and not dropped).
 * 2. The quiz is built from the lesson's own text. A video lesson has no text, so the readings of the
 *    same module are used instead.
 * 3. The AI answer is validated in Java; one retry if it is unusable.
 * 4. The correct answers stay in the student's session until they submit (see PendingQuiz).
 *
 * Quizzes are practice only: they are not stored in the database and don't affect certificates.
 */
@Service
public class QuizService {

    private static final Logger log = LoggerFactory.getLogger(QuizService.class);

    static final int MIN_TEXT = 150;
    static final int MAX_TEXT = 12_000;
    private static final String SESSION_KEY = "AI_QUIZZES";
    private static final int KEEP_IN_SESSION = 5;

    private final QuizGenerator generator;
    private final LessonRepository lessons;
    private final StudentService studentService;
    private final CurrentUser currentUser;
    private final QuizRateLimit rateLimit;
    private final TransactionTemplate readOnly;

    public QuizService(QuizGenerator generator, LessonRepository lessons, StudentService studentService,
                       CurrentUser currentUser, QuizRateLimit rateLimit, PlatformTransactionManager txManager) {
        this.generator = generator;
        this.lessons = lessons;
        this.studentService = studentService;
        this.currentUser = currentUser;
        this.rateLimit = rateLimit;
        this.readOnly = new TransactionTemplate(txManager);
        this.readOnly.setReadOnly(true);
    }

    private record Material(String title, String text) {
    }

    /**
     * Not @Transactional on purpose: the AI call can take several seconds, and holding one of the few
     * database connections that long would slow everyone down. The lesson is read in a short transaction.
     */
    public QuizDto generate(long lessonId, HttpSession session) {
        long studentId = currentUser.id();
        Material material = readOnly.execute(status -> material(studentId, lessonId));
        rateLimit.acquire(studentId);

        GeneratedQuiz quiz = generateValid(material);
        PendingQuiz pending = new PendingQuiz(UUID.randomUUID().toString(), lessonId, quiz);
        quizzes(session).put(pending.id(), pending);
        return pending.forStudent();
    }

    /** Scores a quiz from this session. Each quiz can be submitted once. */
    public QuizResultDto submit(String quizId, List<Integer> answers, HttpSession session) {
        PendingQuiz pending = quizzes(session).remove(quizId);
        if (pending == null) {
            throw new NotFoundException("This quiz has expired or was already submitted. Generate a new one.");
        }
        return pending.grade(answers);
    }

    private Material material(long studentId, long lessonId) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson", lessonId));
        studentService.requireEnrolled(studentId, lesson.getModule().getCourse().getId());

        String text;
        if (lesson.getType() == LessonType.TEXT) {
            text = lesson.getMainContent();
        } else {
            // a video has no text we can read: use the readings of the same module
            text = lesson.getModule().getLessons().stream()
                    .filter(l -> l.getType() == LessonType.TEXT)
                    .map(l -> "## " + l.getTitle() + "\n" + l.getMainContent())
                    .collect(Collectors.joining("\n\n"));
        }
        text = text == null ? "" : text.trim();
        if (text.length() < MIN_TEXT) {
            throw new ValidationException(lesson.getType() == LessonType.TEXT
                    ? "This lesson has too little text to build a quiz from."
                    : "This video has no reading in its module to build a quiz from.");
        }
        if (text.length() > MAX_TEXT) {
            text = text.substring(0, MAX_TEXT);
        }
        return new Material(lesson.getTitle(), text);
    }

    private GeneratedQuiz generateValid(Material material) {
        String fallbackTitle = "Quiz: " + material.title();
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                return QuizValidator.validate(generator.generate(material.title(), material.text()), fallbackTitle);
            } catch (AiResponseException e) {
                log.warn("Unusable AI quiz (attempt {}): {}", attempt, e.getMessage());
            }
        }
        throw new ServiceUnavailableException("The AI returned a quiz we couldn't use. Please try again.");
    }

    /** The student's open quizzes, newest last; only the last few are kept. */
    @SuppressWarnings("unchecked")
    private static Map<String, PendingQuiz> quizzes(HttpSession session) {
        synchronized (session) {
            Object stored = session.getAttribute(SESSION_KEY);
            if (stored instanceof Map<?, ?> map) {
                return (Map<String, PendingQuiz>) map;
            }
            Map<String, PendingQuiz> created = java.util.Collections.synchronizedMap(
                    new LinkedHashMap<>(8, 0.75f, false) {
                        @Override
                        protected boolean removeEldestEntry(Map.Entry<String, PendingQuiz> eldest) {
                            return size() > KEEP_IN_SESSION;
                        }
                    });
            session.setAttribute(SESSION_KEY, created);
            return created;
        }
    }
}
