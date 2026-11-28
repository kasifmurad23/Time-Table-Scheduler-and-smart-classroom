package com.tssc.backend.controller;

import com.tssc.backend.dto.request.CandidateResponseRequest;
import com.tssc.backend.dto.request.CreateSubstitutionRequest;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.service.SubstitutionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/substitutions")
@PreAuthorize("hasRole('FACULTY')")
public class SubstitutionController {
    private final SubstitutionService service;
    private final AppUserRepository users;

    public SubstitutionController(SubstitutionService s, AppUserRepository u) {
        service = s;
        users = u;
    }

    private String faculty(HttpServletRequest req) {
        AppUser u = users.findById((String) req.getAttribute("userId")).orElseThrow();
        if (u.getFacultyId() == null)
            throw new NoSuchElementException("Faculty account is not linked to a faculty record");
        return u.getFacultyId();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(HttpServletRequest req, @Valid @RequestBody CreateSubstitutionRequest body) {
        return service.create(faculty(req), body.entryId(), body.reason());
    }

    @GetMapping("/mine")
    public List<Map<String, Object>> mine(HttpServletRequest req) {
        return service.myRequests(faculty(req));
    }

    @GetMapping("/covering")
    public List<Map<String, Object>> covering(HttpServletRequest req) {
        return service.covering(faculty(req));
    }

    @GetMapping("/inbox")
    public List<Map<String, Object>> inbox(HttpServletRequest req) {
        return service.inbox(faculty(req));
    }

    @PutMapping("/{id}/response")
    public Map<String, Object> respond(HttpServletRequest req, @PathVariable String id, @Valid @RequestBody CandidateResponseRequest body) {
        return service.respond(faculty(req), id, body.response());
    }

    @PostMapping("/{id}/resolve")
    public Map<String, Object> resolve(HttpServletRequest req, @PathVariable String id) {
        return Map.of("resolved", service.resolveIfInvolved(faculty(req), id));
    }

    @PostMapping("/sweep")
    public Map<String, Object> sweep() {
        return Map.of("resolved_count", service.sweep());
    }
}
