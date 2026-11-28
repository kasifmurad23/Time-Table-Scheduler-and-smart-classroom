package com.tssc.backend.controller;

import com.tssc.backend.dto.request.CreateTimetableVersionRequest;
import com.tssc.backend.dto.request.TimetableEntryRequest;
import com.tssc.backend.service.TimetableService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TimetableController {
    private final TimetableService service;

    public TimetableController(TimetableService s) {
        service = s;
    }

    @GetMapping("/timetables")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Map<String, Object>> list(Authentication auth) {
        return service.list(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @GetMapping("/timetables/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public Map<String, Object> get(@PathVariable String id, Authentication auth) {
        return service.get(id, auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @PostMapping("/admin/timetables")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> create(@Valid @RequestBody CreateTimetableVersionRequest body, HttpServletRequest req) {
        return service.create(body, (String) req.getAttribute("userId"));
    }

    @PostMapping("/admin/timetables/{id}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> addEntries(@PathVariable String id, @Valid @RequestBody List<@Valid TimetableEntryRequest> body) {
        return service.addEntries(id, body);
    }

    public record StatusRequest(String status) {
    }

    @PatchMapping("/admin/timetables/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> status(@PathVariable String id, @RequestBody StatusRequest req) {
        return service.publish(id, req.status());
    }

    @PostMapping("/admin/timetables/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> publish(@PathVariable String id) {
        return service.publish(id, "published");
    }

    @PostMapping("/admin/timetables/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> archive(@PathVariable String id) {
        return service.publish(id, "archived");
    }
}
