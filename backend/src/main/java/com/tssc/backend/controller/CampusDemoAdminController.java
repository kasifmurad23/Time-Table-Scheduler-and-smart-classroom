package com.tssc.backend.controller;

import com.tssc.backend.dto.response.CampusDemoDashboardResponse;
import com.tssc.backend.entity.AcademicSchemeEntity;
import com.tssc.backend.entity.CourseOfferingEntity;
import com.tssc.backend.entity.StudentBatchEntity;
import com.tssc.backend.repository.AcademicSchemeRepository;
import com.tssc.backend.repository.CourseOfferingRepository;
import com.tssc.backend.repository.StudentBatchRepository;
import com.tssc.backend.service.CampusDemoDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class CampusDemoAdminController {
    private final CampusDemoDashboardService dashboard;
    private final AcademicSchemeRepository schemes;
    private final CourseOfferingRepository offerings;
    private final StudentBatchRepository batches;

    public CampusDemoAdminController(CampusDemoDashboardService dashboard,
                                     AcademicSchemeRepository schemes,
                                     CourseOfferingRepository offerings,
                                     StudentBatchRepository batches) {
        this.dashboard = dashboard;
        this.schemes = schemes;
        this.offerings = offerings;
        this.batches = batches;
    }

    @GetMapping("/campus-demo/report")
    public CampusDemoDashboardResponse report() {
        return dashboard.getReport();
    }

    @GetMapping("/academic-schemes")
    public List<AcademicSchemeEntity> academicSchemes() {
        return schemes.findAll();
    }

    @GetMapping("/course-offerings")
    public List<CourseOfferingEntity> courseOfferings() {
        return offerings.findAll();
    }

    @GetMapping("/student-batches")
    public List<StudentBatchEntity> studentBatches() {
        return batches.findAll();
    }
}
