package com.elearning.service;

import com.elearning.exception.NotFoundException;
import com.elearning.model.Certificate;
import com.elearning.model.CompletionStatus;
import com.elearning.model.Enrollment;
import com.elearning.model.EnrollmentStatus;
import com.elearning.query.ProgressQueries;
import com.elearning.repository.CertificateRepository;
import com.elearning.repository.EnrollmentRepository;
import com.elearning.web.dto.CourseDtos.CertificateDto;
import com.elearning.web.dto.CourseDtos.CompletionDto;
import com.elearning.web.dto.CourseDtos.ProgressResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * The core rule of the topic: a certificate is issued automatically as soon as a student has
 * completed every lesson AND passed every assignment of a course. It is checked after a lesson is
 * completed and after a submission is graded.
 */
@Service
public class CertificateService {

    private final EnrollmentRepository enrollments;
    private final CertificateRepository certificates;
    private final ProgressQueries progressQueries;

    public CertificateService(EnrollmentRepository enrollments, CertificateRepository certificates,
                              ProgressQueries progressQueries) {
        this.enrollments = enrollments;
        this.certificates = certificates;
        this.progressQueries = progressQueries;
    }

    @Transactional
    public ProgressResult checkAndIssue(long studentId, long courseId) {
        CompletionStatus status = progressQueries.completionStatus(studentId, courseId);
        Optional<Enrollment> maybeEnrollment = enrollments.findByStudentIdAndCourseId(studentId, courseId);
        if (maybeEnrollment.isEmpty() || maybeEnrollment.get().getStatus() == EnrollmentStatus.DROPPED) {
            return new ProgressResult(CompletionDto.from(status), null, false);
        }
        Enrollment enrollment = maybeEnrollment.get();

        Optional<Certificate> existing = certificates.findByEnrollmentId(enrollment.getId());
        if (existing.isPresent()) {
            return new ProgressResult(CompletionDto.from(status), toDto(existing.get()), false);
        }
        if (!status.isComplete()) {
            return new ProgressResult(CompletionDto.from(status), null, false);
        }

        Instant now = Instant.now();
        enrollment.complete();
        Certificate certificate = certificates.save(Certificate.issueFor(enrollment, now));
        return new ProgressResult(CompletionDto.from(status), toDto(certificate), true);
    }

    @Transactional(readOnly = true)
    public List<CertificateDto> forStudent(long studentId) {
        return certificates.findAllForStudent(studentId).stream().map(CertificateService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CertificateDto verify(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        return certificates.findWithDetailsByCode(normalized)
                .map(CertificateService::toDto)
                .orElseThrow(() -> new NotFoundException("Certificate", normalized));
    }

    static CertificateDto toDto(Certificate c) {
        Enrollment e = c.getEnrollment();
        return new CertificateDto(c.getVerificationCode(), e.getCourse().getId(), e.getCourse().getTitle(),
                e.getStudent().getFullName(), e.getCourse().getInstructor().getFullName(), c.getIssuedAt());
    }
}
