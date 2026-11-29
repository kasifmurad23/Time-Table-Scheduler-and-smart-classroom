package com.tssc.backend.controller;

import com.tssc.backend.dto.request.CandidateResponseRequest;
import com.tssc.backend.dto.request.CreateSubstitutionRequest;
import com.tssc.backend.dto.response.CandidateResponseResult;
import com.tssc.backend.dto.response.CoveringSubstitutionResponse;
import com.tssc.backend.dto.response.MySubstitutionResponse;
import com.tssc.backend.dto.response.SubstitutionCreateResponse;
import com.tssc.backend.dto.response.SubstitutionInboxResponse;
import com.tssc.backend.dto.response.SubstitutionResolutionResponse;
import com.tssc.backend.dto.response.SubstitutionSweepResponse;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.service.SubstitutionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
    public SubstitutionCreateResponse create(HttpServletRequest req, @Valid @RequestBody CreateSubstitutionRequest body) {
        return service.create(faculty(req), body.entryId(), body.lectureDate(), body.reason());
    }

    @GetMapping("/mine")
    public List<MySubstitutionResponse> mine(HttpServletRequest req) {
        return service.myRequests(faculty(req));
    }

    @GetMapping("/covering")
    public List<CoveringSubstitutionResponse> covering(HttpServletRequest req) {
        return service.covering(faculty(req));
    }

    @GetMapping("/inbox")
    public List<SubstitutionInboxResponse> inbox(HttpServletRequest req) {
        return service.inbox(faculty(req));
    }

    @PutMapping("/{id}/response")
    public CandidateResponseResult respond(HttpServletRequest req, @PathVariable String id, @Valid @RequestBody CandidateResponseRequest body) {
        return service.respond(faculty(req), id, body.response());
    }

    @PostMapping("/{id}/resolve")
    public SubstitutionResolutionResponse resolve(HttpServletRequest req, @PathVariable String id) {
        return new SubstitutionResolutionResponse(service.resolveIfInvolved(faculty(req), id));
    }

    @PostMapping("/sweep")
    public SubstitutionSweepResponse sweep() {
        return new SubstitutionSweepResponse(service.sweep());
    }
}
