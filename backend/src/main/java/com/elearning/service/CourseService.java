package com.elearning.service;

import com.elearning.common.PageResult;
import com.elearning.exception.NotFoundException;
import com.elearning.model.Assignment;
import com.elearning.model.CompletionStatus;
import com.elearning.model.Course;
import com.elearning.model.CourseModule;
import com.elearning.model.Enrollment;
import com.elearning.model.EnrollmentStatus;
import com.elearning.model.Lesson;
import com.elearning.model.Role;
import com.elearning.model.Submission;
import com.elearning.query.CatalogQueries;
import com.elearning.query.CatalogQueries.CourseSummary;
import com.elearning.query.ProgressQueries;
import com.elearning.repository.CertificateRepository;
import com.elearning.repository.CourseRepository;
import com.elearning.repository.EnrollmentRepository;
import com.elearning.repository.LessonProgressRepository;
import com.elearning.repository.SubmissionRepository;
import com.elearning.security.AppUserDetails;
import com.elearning.security.CurrentUser;
import com.elearning.web.dto.CourseDtos.AssignmentDto;
import com.elearning.web.dto.CourseDtos.CompletionDto;
import com.elearning.web.dto.CourseDtos.CourseDetailDto;
import com.elearning.web.dto.CourseDtos.LessonDto;
import com.elearning.web.dto.CourseDtos.ModuleDto;
import com.elearning.web.dto.CourseDtos.SubmissionDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Read side of courses: the public catalog and the course page (what each viewer may see). */
@Service
public class CourseService {

    public static final int MAX_PAGE_SIZE = 100;

    private final CourseRepository courses;
    private final CatalogQueries catalogQueries;
    private final ProgressQueries progressQueries;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository progress;
    private final SubmissionRepository submissions;
    private final CertificateRepository certificates;
    private final CurrentUser currentUser;

    public CourseService(CourseRepository courses, CatalogQueries catalogQueries, ProgressQueries progressQueries,
                         EnrollmentRepository enrollments, LessonProgressRepository progress,
                         SubmissionRepository submissions, CertificateRepository certificates,
                         CurrentUser currentUser) {
        this.courses = courses;
        this.catalogQueries = catalogQueries;
        this.progressQueries = progressQueries;
        this.enrollments = enrollments;
        this.progress = progress;
        this.submissions = submissions;
        this.certificates = certificates;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PageResult<CourseSummary> catalog(String search, String category, String sort, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        return catalogQueries.search(search, category, sort, Math.max(0, page), safeSize);
    }

    @Transactional(readOnly = true)
    public List<String> categories() {
        return courses.findAllCategories();
    }

    /**
     * The course page. Everyone sees the outline; enrolled students additionally see lesson content,
     * which lessons they finished, their submissions and progress; the owning instructor and admins
     * see all content.
     */
    @Transactional(readOnly = true)
    public CourseDetailDto detail(long courseId) {
        Course course = courses.findById(courseId).orElseThrow(() -> new NotFoundException("Course", courseId));
        Optional<AppUserDetails> viewer = currentUser.get();

        String access = "PUBLIC";
        Enrollment enrollment = null;
        if (viewer.isPresent()) {
            AppUserDetails v = viewer.get();
            if (v.getRole() == Role.ADMIN || (v.getRole() == Role.INSTRUCTOR && course.isTaughtBy(v.getId()))) {
                access = "OWNER";
            } else if (v.getRole() == Role.STUDENT) {
                enrollment = enrollments.findByStudentIdAndCourseId(v.getId(), courseId).orElse(null);
                if (enrollment != null && enrollment.getStatus() != EnrollmentStatus.DROPPED) {
                    access = "ENROLLED";
                }
            }
        }
        // an archived course is gone for everyone except its enrolled students, its instructor and admins
        if (course.isArchived() && access.equals("PUBLIC")) {
            throw new NotFoundException("Course", courseId);
        }
        boolean showContent = !access.equals("PUBLIC");
        boolean isStudentView = access.equals("ENROLLED");

        Set<Long> completedLessons = isStudentView
                ? progress.findCompletedLessonIds(viewer.get().getId(), courseId)
                : Set.of();
        Map<Long, Submission> mySubmissions = isStudentView
                ? submissions.findForStudentInCourse(viewer.get().getId(), courseId).stream()
                    .collect(Collectors.toMap(s -> s.getAssignment().getId(), Function.identity()))
                : Map.of();

        List<ModuleDto> moduleDtos = new ArrayList<>();
        for (CourseModule module : course.getModules()) {
            List<LessonDto> lessonDtos = new ArrayList<>();
            for (Lesson lesson : module.getLessons()) {
                lessonDtos.add(new LessonDto(lesson.getId(), lesson.getType(), lesson.getTitle(),
                        lesson.getDurationMin(), lesson.getOrderIndex(),
                        showContent ? lesson.getMainContent() : null,
                        isStudentView ? completedLessons.contains(lesson.getId()) : null));
            }
            moduleDtos.add(new ModuleDto(module.getId(), module.getTitle(), module.getOrderIndex(), lessonDtos));
        }

        List<AssignmentDto> assignmentDtos = new ArrayList<>();
        for (Assignment assignment : course.getAssignments()) {
            Submission mine = mySubmissions.get(assignment.getId());
            assignmentDtos.add(AssignmentDto.from(assignment, mine == null ? null : SubmissionDto.from(mine)));
        }

        CompletionDto completion = null;
        String certificateCode = null;
        if (isStudentView) {
            CompletionStatus status = progressQueries.completionStatus(viewer.get().getId(), courseId);
            completion = CompletionDto.from(status);
            certificateCode = certificates.findByEnrollmentId(enrollment.getId())
                    .map(c -> c.getVerificationCode()).orElse(null);
        }

        return new CourseDetailDto(course.getId(), course.getTitle(), course.getDescription(), course.getCategory(),
                course.getStartDate(), course.getEndDate(), course.getPassMarkPercent(), course.hasEnded(), course.isArchived(),
                course.getInstructor().getId(), course.getInstructor().getFullName(),
                catalogQueries.countActiveEnrollments(courseId), course.getLessonCount(), access,
                enrollment == null ? null : enrollment.getStatus().name(),
                moduleDtos, assignmentDtos, completion, certificateCode);
    }
}
