package com.tssc.backend.controller;

import com.tssc.backend.dto.response.TimetableSnapshotResponse;
import com.tssc.backend.service.TimetableSnapshotService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/admin/timetable")
@PreAuthorize("hasRole('ADMIN')")
public class TimetableSnapshotController {
    private final TimetableSnapshotService service;

    public TimetableSnapshotController(TimetableSnapshotService service) {
        this.service = service;
    }

    @GetMapping("/snapshot")
    public TimetableSnapshotResponse snapshot(@RequestParam(required = false) String institutionId,
                                              @RequestParam(required = false) String programId,
                                              @RequestParam(required = false) Integer semester) {
        return service.build(institutionId, programId, semester);
    }
}
