package com.route.lms.certificate.controller;

import com.route.lms.certificate.dto.CertificateResponse;
import com.route.lms.certificate.service.CertificateService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    /** Public: an employer can check a certificate without an account. */
    @GetMapping("/verify/{code}")
    @SecurityRequirements
    public CertificateResponse verify(@PathVariable String code) {
        return certificateService.verify(code);
    }
}
