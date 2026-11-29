package com.tssc.backend.controller;

import com.tssc.backend.entity.AppUser;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse;
import com.tssc.backend.dto.response.FacultyAvailabilityResponse;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.service.SubstitutionService;
import com.tssc.backend.service.TimetableService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.time.LocalDate;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/faculty")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyTimetableController {
    private final TimetableService timetables;
    private final SubstitutionService substitutions;
    private final AppUserRepository users;

    public FacultyTimetableController(TimetableService t, SubstitutionService substitutions, AppUserRepository u) {
        timetables = t;
        this.substitutions = substitutions;
        users = u;
    }

    @GetMapping("/timetable")
    public List<TimetableEntryDetailsResponse> timetable(HttpServletRequest req) {
        AppUser u = users.findById((String) req.getAttribute("userId")).orElseThrow();
        if (u.getFacultyId() == null)
            throw new NoSuchElementException("Faculty account is not linked to a faculty record");
        return timetables.facultyEntries(u.getFacultyId());
    }

    @GetMapping("/availability")
    public List<FacultyAvailabilityResponse> availability(HttpServletRequest req,
                                                          @RequestParam("entryId") String entryId,
                                                          @RequestParam("lectureDate") LocalDate lectureDate) {
        AppUser u = users.findById((String) req.getAttribute("userId")).orElseThrow();
        if (u.getFacultyId() == null)
            throw new NoSuchElementException("Faculty account is not linked to a faculty record");
        return substitutions.availableCandidates(u.getFacultyId(), entryId, lectureDate);
    }
}
