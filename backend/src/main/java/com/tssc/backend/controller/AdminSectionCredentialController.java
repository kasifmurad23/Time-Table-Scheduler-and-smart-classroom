package com.tssc.backend.controller;

import com.tssc.backend.dto.request.SectionAccessStatusRequest;
import com.tssc.backend.dto.response.IssuedSectionCredentialResponse;
import com.tssc.backend.dto.response.SectionCredentialResponse;
import com.tssc.backend.service.SectionCredentialService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/sections/access")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSectionCredentialController {
    private final SectionCredentialService credentials;

    public AdminSectionCredentialController(SectionCredentialService credentials) {
        this.credentials = credentials;
    }

    @GetMapping
    public List<SectionCredentialResponse> list() {
        return credentials.list();
    }

    @PostMapping("/{sectionId}/credentials")
    public ResponseEntity<IssuedSectionCredentialResponse> create(@PathVariable String sectionId) {
        return oneTimeResponse(credentials.create(sectionId));
    }

    @PostMapping("/{sectionId}/reset")
    public ResponseEntity<IssuedSectionCredentialResponse> reset(@PathVariable String sectionId) {
        return oneTimeResponse(credentials.reset(sectionId));
    }

    @PatchMapping("/{sectionId}/active")
    public SectionCredentialResponse setActive(@PathVariable String sectionId,
                                               @RequestBody SectionAccessStatusRequest request) {
        return credentials.setActive(sectionId, request.active());
    }

    private ResponseEntity<IssuedSectionCredentialResponse> oneTimeResponse(IssuedSectionCredentialResponse issued) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(issued);
    }
}
