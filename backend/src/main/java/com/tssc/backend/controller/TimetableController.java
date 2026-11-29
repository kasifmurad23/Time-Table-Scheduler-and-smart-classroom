package com.tssc.backend.controller;

import com.tssc.backend.dto.request.CreateTimetableVersionRequest;
import com.tssc.backend.dto.request.TimetableEntryRequest;
import com.tssc.backend.dto.request.StatusRequest;
import com.tssc.backend.dto.response.TimetableDetailsResponse;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse;
import com.tssc.backend.dto.response.TimetableVersionResponse;
import com.tssc.backend.service.TimetableService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TimetableController {
    private final TimetableService service;

    public TimetableController(TimetableService s) {
        service = s;
    }

    @GetMapping("/timetables")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<TimetableVersionResponse> list(Authentication auth) {
        return service.list(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @GetMapping("/timetables/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public TimetableDetailsResponse get(@PathVariable String id, Authentication auth) {
        return service.get(id, auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @PostMapping("/admin/timetables")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableVersionResponse create(@Valid @RequestBody CreateTimetableVersionRequest body, HttpServletRequest req) {
        return service.create(body, (String) req.getAttribute("userId"));
    }

    @PostMapping("/admin/timetables/{id}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public List<TimetableEntryDetailsResponse> addEntries(@PathVariable String id, @Valid @RequestBody List<@Valid TimetableEntryRequest> body) {
        return service.addEntries(id, body);
    }

    @PatchMapping("/admin/timetables/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableVersionResponse status(@PathVariable String id, @RequestBody StatusRequest req) {
        return service.publish(id, req.status());
    }

    @PostMapping("/admin/timetables/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableVersionResponse publish(@PathVariable String id) {
        return service.publish(id, "published");
    }

    @PostMapping("/admin/timetables/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableVersionResponse archive(@PathVariable String id) {
        return service.publish(id, "archived");
    }
}
