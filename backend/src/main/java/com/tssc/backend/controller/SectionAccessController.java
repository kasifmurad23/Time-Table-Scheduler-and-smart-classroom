package com.tssc.backend.controller;

import com.tssc.backend.dto.request.SectionPasskeyRequest;
import com.tssc.backend.dto.response.SectionAccessResponse;
import com.tssc.backend.service.SectionAccessService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/sections")
public class SectionAccessController {
    private final SectionAccessService service;

    public SectionAccessController(SectionAccessService s) {
        service = s;
    }

    @PostMapping("/access")
    public SectionAccessResponse access(@Valid @RequestBody SectionPasskeyRequest request) {
        return service.access(request.code(), request.passkey());
    }
}
