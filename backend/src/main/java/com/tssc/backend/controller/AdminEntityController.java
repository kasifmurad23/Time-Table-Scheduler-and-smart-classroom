package com.tssc.backend.controller;

import com.tssc.backend.dto.request.AdminEntityRequest;
import com.tssc.backend.service.AdminEntityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEntityController {
    private final AdminEntityService service;

    public AdminEntityController(AdminEntityService service) {
        this.service = service;
    }

    private AdminEntityService.Resource resource(HttpServletRequest request) {
        String path = request.getRequestURI().substring("/api/admin/".length());
        String name = path.split("/")[0].replace('-', '_').toUpperCase(Locale.ROOT);
        try {
            return AdminEntityService.Resource.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new NoSuchElementException("Unknown resource");
        }
    }

    @GetMapping({"/institutions", "/departments", "/programs", "/sections", "/rooms", "/courses", "/section_courses", "/faculty", "/time_slots", "/constraints"})
    public List<Map<String, Object>> list(HttpServletRequest req) {
        return service.list(resource(req));
    }

    @GetMapping({"/institutions/{id}", "/departments/{id}", "/programs/{id}", "/sections/{id}", "/rooms/{id}", "/courses/{id}", "/section_courses/{id}", "/faculty/{id}", "/time_slots/{id}", "/constraints/{id}"})
    public Map<String, Object> get(HttpServletRequest req, @PathVariable String id) {
        return service.get(resource(req), id);
    }

    @PostMapping({"/institutions", "/departments", "/programs", "/sections", "/rooms", "/courses", "/section_courses", "/faculty", "/time_slots", "/constraints"})
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(HttpServletRequest req, @Valid @RequestBody AdminEntityRequest body) {
        return service.create(resource(req), body.fields());
    }

    @PutMapping({"/institutions/{id}", "/departments/{id}", "/programs/{id}", "/sections/{id}", "/rooms/{id}", "/courses/{id}", "/section_courses/{id}", "/faculty/{id}", "/time_slots/{id}", "/constraints/{id}"})
    public Map<String, Object> update(HttpServletRequest req, @PathVariable String id, @Valid @RequestBody AdminEntityRequest body) {
        return service.update(resource(req), id, body.fields());
    }

    @DeleteMapping({"/institutions/{id}", "/departments/{id}", "/programs/{id}", "/sections/{id}", "/rooms/{id}", "/courses/{id}", "/section_courses/{id}", "/faculty/{id}", "/time_slots/{id}", "/constraints/{id}"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(HttpServletRequest req, @PathVariable String id) {
        service.delete(resource(req), id);
    }

    public record QualificationUpdate(List<String> courseIds) {
    }

    @GetMapping("/faculty/{id}/qualifications")
    public List<Map<String, String>> qualifications(@PathVariable String id) {
        return service.qualifications(id);
    }

    @PutMapping("/faculty/{id}/qualifications")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setQualifications(@PathVariable String id, @RequestBody QualificationUpdate update) {
        service.setQualifications(id, update.courseIds() == null ? List.of() : update.courseIds());
    }
}
