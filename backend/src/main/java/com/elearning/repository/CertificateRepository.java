package com.elearning.repository;

import com.elearning.model.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    Optional<Certificate> findByEnrollmentId(Long enrollmentId);

    /** Loads certificate + enrollment + student + course + instructor in one query (join fetch). */
    @Query("""
            select c from Certificate c
            join fetch c.enrollment e
            join fetch e.student
            join fetch e.course co
            join fetch co.instructor
            where c.verificationCode = :code
            """)
    Optional<Certificate> findWithDetailsByCode(@Param("code") String code);

    @Query("""
            select c from Certificate c
            join fetch c.enrollment e
            join fetch e.student
            join fetch e.course co
            join fetch co.instructor
            where e.student.id = :studentId
            order by c.issuedAt desc
            """)
    List<Certificate> findAllForStudent(@Param("studentId") Long studentId);
}
