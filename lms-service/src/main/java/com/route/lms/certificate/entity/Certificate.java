package com.route.lms.certificate.entity;

import com.route.lms.enrollment.entity.Enrollment;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Created with the Builder pattern: Certificate.builder()...build() (Lombok writes the builder). */
@Entity
@Table(name = "certificates")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", unique = true)
    private Enrollment enrollment;

    @Column(nullable = false, unique = true, length = 8)
    private String verificationCode;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal finalGrade;

    @Column(nullable = false, updatable = false)
    private LocalDateTime issuedAt;
}
