package com.tssc.backend.controller;

import com.tssc.backend.dto.request.ForceSubstitutionAssignmentRequest;
import com.tssc.backend.service.SubstitutionService;
import com.tssc.backend.dto.response.AdminSubstitutionResponse;
import com.tssc.backend.dto.response.SubstitutionPenaltyResponse;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/substitutions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSubstitutionController {
    private final SubstitutionService service;
    private final AppUserRepository users;

    public AdminSubstitutionController(SubstitutionService s, AppUserRepository users) {
        service = s;
        this.users = users;
    }

    @GetMapping
    public List<AdminSubstitutionResponse> list() {
        return service.adminRequests();
    }

    @PostMapping("/{id}/assignment")
    public com.tssc.backend.dto.response.SubstitutionCreateResponse forceAssign(
            HttpServletRequest request, @PathVariable String id,
            @Valid @RequestBody ForceSubstitutionAssignmentRequest body) {
        AppUser admin = users.findById((String) request.getAttribute("userId")).orElseThrow();
        return service.forceAssign(id, body.facultyId(), admin.getId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() {
        service.clearAll();
    }

    @GetMapping("/penalties")
    public List<SubstitutionPenaltyResponse> penalties() {
        return service.penaltiesList();
    }
}
