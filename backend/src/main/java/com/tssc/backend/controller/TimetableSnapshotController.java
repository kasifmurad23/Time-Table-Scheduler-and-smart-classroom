package com.tssc.backend.controller;

import com.tssc.backend.dto.ApiDtos.GenerateRequest;
import com.tssc.backend.service.TimetableSnapshotService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/timetable")
@PreAuthorize("hasRole('ADMIN')")
public class TimetableSnapshotController {
    private final TimetableSnapshotService service;

    public TimetableSnapshotController(TimetableSnapshotService service) {
        this.service = service;
    }

    @GetMapping("/snapshot")
    public GenerateRequest snapshot() {
        return service.build();
    }
}
