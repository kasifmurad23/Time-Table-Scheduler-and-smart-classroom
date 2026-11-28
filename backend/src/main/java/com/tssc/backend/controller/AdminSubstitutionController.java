package com.tssc.backend.controller;

import com.tssc.backend.service.SubstitutionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/substitutions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSubstitutionController {
    private final SubstitutionService service;

    public AdminSubstitutionController(SubstitutionService s) {
        service = s;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return service.adminRequests();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() {
        service.clearAll();
    }

    @GetMapping("/penalties")
    public List<Map<String, Object>> penalties() {
        return service.penaltiesList();
    }
}
