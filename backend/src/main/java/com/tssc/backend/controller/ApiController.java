package com.tssc.backend.controller;

import com.tssc.backend.dto.request.ApiDtos.*;
import com.tssc.backend.dto.request.CreateTimetableVersionRequest;
import com.tssc.backend.dto.request.TimetableEntryRequest;
import com.tssc.backend.dto.request.SendEmailRequest;
import com.tssc.backend.service.EmailService;
import com.tssc.backend.service.TimetableService;
import com.tssc.backend.solver.TimetableSolver;
import com.tssc.backend.dto.response.GenerateResponse;
import com.tssc.backend.dto.response.HealthResponse;
import com.tssc.backend.dto.response.PenaltyResponse;
import com.tssc.backend.dto.response.RankSubstitutesResponse;
import com.tssc.backend.dto.response.RankedCandidateResponse;
import com.tssc.backend.dto.response.ResolveSubstitutesResponse;
import com.tssc.backend.dto.response.SendEmailResponse;
import com.tssc.backend.dto.response.TimetableEntryResponse;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.NoSuchElementException;

@RestController
public class ApiController {
    private static final Logger log = LoggerFactory.getLogger(ApiController.class);
    private final TimetableSolver solver;
    private final EmailService emailService;
    private final TimetableService timetables;

    public ApiController(TimetableSolver solver, EmailService emailService, TimetableService timetables) {
        this.solver = solver;
        this.emailService = emailService;
        this.timetables = timetables;
    }

    @GetMapping({"/health", "/api/health"})
    public HealthResponse health() {
        return new HealthResponse("ok");
    }

    @PostMapping({"/generate", "/api/generate"})
    @PreAuthorize("hasRole('ADMIN')")
    public GenerateResponse generate(@Valid @RequestBody GenerateRequest request, HttpServletRequest servletRequest) {
        if (request.getInstitutionId() == null || request.getInstitutionId().isBlank())
            return GenerateResponse.missingInput("Select or configure an institution before generating a timetable.", "institution");
        if (!timetables.institutionExists(request.getInstitutionId()))
            return GenerateResponse.missingInput("The selected institution is no longer available. Refresh the institutional context before generating.", "institution");

        GenerateResponse result = solver.solve(request);
        if (!"ok".equals(result.status())) return result;
        if (result.entries().isEmpty())
            return GenerateResponse.missingInput("No schedulable sessions were found. Add eligible section-course assignments before generating.", "section_courses");

        List<TimetableEntryRequest> entries = result.entries().stream()
                .map(e -> new TimetableEntryRequest(e.sectionId(), e.courseId(), e.facultyId(), e.roomId(),
                        e.timeSlotId(), e.isElective(), e.batch()))
                .toList();
        try {
            var version = timetables.createGenerated(
                    new CreateTimetableVersionRequest(request.getInstitutionId(), result.violations()),
                    entries,
                    (String) servletRequest.getAttribute("userId"));
            return result.persisted(version.id());
        } catch (NoSuchElementException e) {
            return GenerateResponse.missingInput(e.getMessage(), "scheduling_data");
        } catch (RuntimeException e) {
            log.error("Failed to persist generated timetable for institution {}", request.getInstitutionId(), e);
            return GenerateResponse.persistenceError("A feasible timetable was found, but it could not be saved. No draft was retained; please try again.");
        }
    }

    @PostMapping({"/substitutions/rank", "/api/substitutions/rank"})
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public RankSubstitutesResponse rank(@Valid @RequestBody RankSubstitutesRequest request) {
        Set<String> sections = new HashSet<>(request.sectionFacultyIds());
        Set<String> courses = new HashSet<>(request.courseFacultyIds());
        Set<String> busy = new HashSet<>(request.busyFacultyIds());
        List<RankedCandidateResponse> ranked = new ArrayList<>();
        for (String id : request.allFacultyIds()) {
            if (id.equals(request.requesterFacultyId()) || busy.contains(id)) continue;
            int priority = sections.contains(id) ? 1 : courses.contains(id) ? 2 : 3;
            ranked.add(new RankedCandidateResponse(id, priority, request.facultyLoads().getOrDefault(id, 0)));
        }
        ranked.sort(Comparator.comparingInt(RankedCandidateResponse::priority).thenComparingInt(RankedCandidateResponse::weeklyLoad));
        return new RankSubstitutesResponse(ranked);
    }

    @PostMapping({"/substitutions/resolve", "/api/substitutions/resolve"})
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResolveSubstitutesResponse resolve(@Valid @RequestBody ResolveSubstitutesRequest request) {
        List<CandidateState> candidates = request.candidates();
        Optional<CandidateState> accepted = candidates.stream().filter(c -> "accepted".equals(c.response()))
                .min(Comparator.comparingInt(CandidateState::priority)
                        .thenComparingInt(CandidateState::weeklyLoad)
                        .thenComparing(c -> c.respondedAt() == null ? "" : c.respondedAt()));
        boolean shouldResolve = request.deadlinePassed() || accepted.isPresent();
        List<PenaltyResponse> penalties = new ArrayList<>();
        if (shouldResolve) for (CandidateState c : candidates) {
            if ("rejected".equals(c.response())) penalties.add(new PenaltyResponse(c.facultyId(), "rejected"));
            else if ("pending".equals(c.response()) || "timed_out".equals(c.response()))
                penalties.add(new PenaltyResponse(c.facultyId(), "timed_out"));
        }
        return new ResolveSubstitutesResponse(shouldResolve ? accepted.map(CandidateState::facultyId).orElse(null) : null,
                shouldResolve, penalties);
    }

    @PostMapping({"/notifications/email", "/api/notifications/email"})
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<SendEmailResponse> email(@Valid @RequestBody SendEmailRequest request) {
        boolean ok = emailService.send(request);
        return ResponseEntity.ok(new SendEmailResponse(ok,
                ok ? "Email sent successfully" : "Failed to dispatch email"));
    }
}
