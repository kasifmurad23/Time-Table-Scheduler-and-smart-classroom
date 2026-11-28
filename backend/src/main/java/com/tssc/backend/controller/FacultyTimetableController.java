package com.tssc.backend.controller;

import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.service.TimetableService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/faculty")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyTimetableController {
    private final TimetableService timetables;
    private final AppUserRepository users;

    public FacultyTimetableController(TimetableService t, AppUserRepository u) {
        timetables = t;
        users = u;
    }

    @GetMapping("/timetable")
    public List<Map<String, Object>> timetable(HttpServletRequest req) {
        AppUser u = users.findById((String) req.getAttribute("userId")).orElseThrow();
        if (u.getFacultyId() == null)
            throw new NoSuchElementException("Faculty account is not linked to a faculty record");
        return timetables.facultyEntries(u.getFacultyId());
    }
}
