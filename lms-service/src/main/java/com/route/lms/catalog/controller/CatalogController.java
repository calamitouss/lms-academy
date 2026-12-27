package com.route.lms.catalog.controller;

import com.route.lms.catalog.dto.CatalogCourse;
import com.route.lms.catalog.dto.CatalogItem;
import com.route.lms.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@SecurityRequirements
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping
    public List<CatalogItem> list() {
        return catalogService.list();
    }

    @GetMapping("/{id}")
    public CatalogCourse details(@PathVariable Long id) {
        return catalogService.details(id);
    }
}
