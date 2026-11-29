package com.tssc.backend.controller;

import com.tssc.backend.dto.response.FacultyAccountActionResponse;
import com.tssc.backend.dto.response.FacultyAccountResponse;
import com.tssc.backend.dto.request.FacultyAccountCreateRequest;
import com.tssc.backend.dto.request.FacultyPasswordResetRequest;
import com.tssc.backend.service.FacultyAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/faculty-accounts")
@PreAuthorize("hasRole('ADMIN')")
public class FacultyAccountController {
    private final FacultyAccountService accounts;

    public FacultyAccountController(FacultyAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    public List<FacultyAccountResponse> list() {
        return accounts.list();
    }

    @PostMapping("/{facultyId}")
    public ResponseEntity<FacultyAccountActionResponse> create(@PathVariable String facultyId,
                                                                 @Valid @RequestBody FacultyAccountCreateRequest request) {
        FacultyAccountActionResponse result = accounts.create(facultyId, request.officialEmail(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.CACHE_CONTROL, CacheControl.noStore().getHeaderValue())
                .body(result);
    }

    @PostMapping("/{facultyId}/reset-password")
    public ResponseEntity<FacultyAccountActionResponse> resetPassword(
            @PathVariable String facultyId, @Valid @RequestBody FacultyPasswordResetRequest request) {
        FacultyAccountActionResponse result = accounts.resetPassword(facultyId, request.password());
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CACHE_CONTROL, CacheControl.noStore().getHeaderValue())
                .body(result);
    }

    @PatchMapping("/{facultyId}/active")
    public FacultyAccountResponse setActive(@PathVariable String facultyId, @RequestBody AccountStatusRequest request) {
        return accounts.setEnabled(facultyId, request.active());
    }

    public record AccountStatusRequest(boolean active) {
    }
}
