package com.route.lms.certificate.repository;

import com.route.lms.certificate.entity.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    boolean existsByVerificationCode(String code);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.student", "enrollment.cohort", "enrollment.cohort.course"})
    Optional<Certificate> findByVerificationCode(String code);

    @Query("""
            select c.enrollment.id as enrollmentId, c.verificationCode as code from Certificate c
            where c.enrollment.student.id = :studentId""")
    List<CodeOfEnrollment> findCodesByStudentId(Long studentId);

    interface CodeOfEnrollment {
        Long getEnrollmentId();

        String getCode();
    }
}
