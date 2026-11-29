package com.tssc.backend.controller;

import com.tssc.backend.dto.request.AdminEntityRequest;
import com.tssc.backend.dto.request.QualificationUpdateRequest;
import com.tssc.backend.dto.response.InstitutionResponse;
import com.tssc.backend.dto.response.DepartmentResponse;
import com.tssc.backend.dto.response.ProgramResponse;
import com.tssc.backend.dto.response.SectionResponse;
import com.tssc.backend.dto.response.RoomResponse;
import com.tssc.backend.dto.response.CourseResponse;
import com.tssc.backend.dto.response.SectionCourseResponse;
import com.tssc.backend.dto.response.FacultyResponse;
import com.tssc.backend.dto.response.FacultyQualificationResponse;
import com.tssc.backend.dto.response.TimeSlotResponse;
import com.tssc.backend.dto.response.SchedulingConstraintResponse;
import com.tssc.backend.service.AdminEntityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEntityController {
    private final AdminEntityService service;

    public AdminEntityController(AdminEntityService service) {
        this.service = service;
    }

    @GetMapping("/institutions")
    public List<InstitutionResponse> listInstitution() { return service.listAs(AdminEntityService.Resource.INSTITUTIONS, InstitutionResponse.class); }

    @GetMapping("/institutions/{id}")
    public InstitutionResponse getInstitution(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.INSTITUTIONS, id, InstitutionResponse.class); }

    @PostMapping("/institutions")
    @ResponseStatus(HttpStatus.CREATED)
    public InstitutionResponse createInstitution(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.INSTITUTIONS, body.fields(), InstitutionResponse.class); }

    @PutMapping("/institutions/{id}")
    public InstitutionResponse updateInstitution(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.INSTITUTIONS, id, body.fields(), InstitutionResponse.class); }

    @DeleteMapping("/institutions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInstitution(@PathVariable String id) { service.delete(AdminEntityService.Resource.INSTITUTIONS, id); }

    @GetMapping("/departments")
    public List<DepartmentResponse> listDepartment() { return service.listAs(AdminEntityService.Resource.DEPARTMENTS, DepartmentResponse.class); }

    @GetMapping("/departments/{id}")
    public DepartmentResponse getDepartment(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.DEPARTMENTS, id, DepartmentResponse.class); }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse createDepartment(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.DEPARTMENTS, body.fields(), DepartmentResponse.class); }

    @PutMapping("/departments/{id}")
    public DepartmentResponse updateDepartment(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.DEPARTMENTS, id, body.fields(), DepartmentResponse.class); }

    @DeleteMapping("/departments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDepartment(@PathVariable String id) { service.delete(AdminEntityService.Resource.DEPARTMENTS, id); }

    @GetMapping("/programs")
    public List<ProgramResponse> listProgram() { return service.listAs(AdminEntityService.Resource.PROGRAMS, ProgramResponse.class); }

    @GetMapping("/programs/{id}")
    public ProgramResponse getProgram(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.PROGRAMS, id, ProgramResponse.class); }

    @PostMapping("/programs")
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramResponse createProgram(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.PROGRAMS, body.fields(), ProgramResponse.class); }

    @PutMapping("/programs/{id}")
    public ProgramResponse updateProgram(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.PROGRAMS, id, body.fields(), ProgramResponse.class); }

    @DeleteMapping("/programs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProgram(@PathVariable String id) { service.delete(AdminEntityService.Resource.PROGRAMS, id); }

    @GetMapping("/sections")
    public List<SectionResponse> listSection() { return service.listAs(AdminEntityService.Resource.SECTIONS, SectionResponse.class); }

    @GetMapping("/sections/{id}")
    public SectionResponse getSection(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.SECTIONS, id, SectionResponse.class); }

    @PostMapping("/sections")
    @ResponseStatus(HttpStatus.CREATED)
    public SectionResponse createSection(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.SECTIONS, body.fields(), SectionResponse.class); }

    @PutMapping("/sections/{id}")
    public SectionResponse updateSection(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.SECTIONS, id, body.fields(), SectionResponse.class); }

    @DeleteMapping("/sections/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSection(@PathVariable String id) { service.delete(AdminEntityService.Resource.SECTIONS, id); }

    @GetMapping("/rooms")
    public List<RoomResponse> listRoom() { return service.listAs(AdminEntityService.Resource.ROOMS, RoomResponse.class); }

    @GetMapping("/rooms/{id}")
    public RoomResponse getRoom(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.ROOMS, id, RoomResponse.class); }

    @PostMapping("/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.ROOMS, body.fields(), RoomResponse.class); }

    @PutMapping("/rooms/{id}")
    public RoomResponse updateRoom(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.ROOMS, id, body.fields(), RoomResponse.class); }

    @DeleteMapping("/rooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable String id) { service.delete(AdminEntityService.Resource.ROOMS, id); }

    @GetMapping("/courses")
    public List<CourseResponse> listCourse() { return service.listAs(AdminEntityService.Resource.COURSES, CourseResponse.class); }

    @GetMapping("/courses/{id}")
    public CourseResponse getCourse(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.COURSES, id, CourseResponse.class); }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.COURSES, body.fields(), CourseResponse.class); }

    @PutMapping("/courses/{id}")
    public CourseResponse updateCourse(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.COURSES, id, body.fields(), CourseResponse.class); }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable String id) { service.delete(AdminEntityService.Resource.COURSES, id); }

    @GetMapping("/section_courses")
    public List<SectionCourseResponse> listSectionCourse() { return service.listAs(AdminEntityService.Resource.SECTION_COURSES, SectionCourseResponse.class); }

    @GetMapping("/section_courses/{id}")
    public SectionCourseResponse getSectionCourse(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.SECTION_COURSES, id, SectionCourseResponse.class); }

    @PostMapping("/section_courses")
    @ResponseStatus(HttpStatus.CREATED)
    public SectionCourseResponse createSectionCourse(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.SECTION_COURSES, body.fields(), SectionCourseResponse.class); }

    @PutMapping("/section_courses/{id}")
    public SectionCourseResponse updateSectionCourse(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.SECTION_COURSES, id, body.fields(), SectionCourseResponse.class); }

    @DeleteMapping("/section_courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSectionCourse(@PathVariable String id) { service.delete(AdminEntityService.Resource.SECTION_COURSES, id); }

    @GetMapping("/faculty")
    public List<FacultyResponse> listFaculty() { return service.listAs(AdminEntityService.Resource.FACULTY, FacultyResponse.class); }

    @GetMapping("/faculty/{id}")
    public FacultyResponse getFaculty(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.FACULTY, id, FacultyResponse.class); }

    @PostMapping("/faculty")
    @ResponseStatus(HttpStatus.CREATED)
    public FacultyResponse createFaculty(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.FACULTY, body.fields(), FacultyResponse.class); }

    @PutMapping("/faculty/{id}")
    public FacultyResponse updateFaculty(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.FACULTY, id, body.fields(), FacultyResponse.class); }

    @DeleteMapping("/faculty/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFaculty(@PathVariable String id) { service.delete(AdminEntityService.Resource.FACULTY, id); }

    @GetMapping("/time_slots")
    public List<TimeSlotResponse> listTimeSlot() { return service.listAs(AdminEntityService.Resource.TIME_SLOTS, TimeSlotResponse.class); }

    @GetMapping("/time_slots/{id}")
    public TimeSlotResponse getTimeSlot(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.TIME_SLOTS, id, TimeSlotResponse.class); }

    @PostMapping("/time_slots")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeSlotResponse createTimeSlot(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.TIME_SLOTS, body.fields(), TimeSlotResponse.class); }

    @PutMapping("/time_slots/{id}")
    public TimeSlotResponse updateTimeSlot(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.TIME_SLOTS, id, body.fields(), TimeSlotResponse.class); }

    @DeleteMapping("/time_slots/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTimeSlot(@PathVariable String id) { service.delete(AdminEntityService.Resource.TIME_SLOTS, id); }

    @GetMapping("/constraints")
    public List<SchedulingConstraintResponse> listSchedulingConstraint() { return service.listAs(AdminEntityService.Resource.CONSTRAINTS, SchedulingConstraintResponse.class); }

    @GetMapping("/constraints/{id}")
    public SchedulingConstraintResponse getSchedulingConstraint(@PathVariable String id) { return service.getAs(AdminEntityService.Resource.CONSTRAINTS, id, SchedulingConstraintResponse.class); }

    @PostMapping("/constraints")
    @ResponseStatus(HttpStatus.CREATED)
    public SchedulingConstraintResponse createSchedulingConstraint(@Valid @RequestBody AdminEntityRequest body) { return service.createAs(AdminEntityService.Resource.CONSTRAINTS, body.fields(), SchedulingConstraintResponse.class); }

    @PutMapping("/constraints/{id}")
    public SchedulingConstraintResponse updateSchedulingConstraint(@PathVariable String id, @Valid @RequestBody AdminEntityRequest body) { return service.updateAs(AdminEntityService.Resource.CONSTRAINTS, id, body.fields(), SchedulingConstraintResponse.class); }

    @DeleteMapping("/constraints/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSchedulingConstraint(@PathVariable String id) { service.delete(AdminEntityService.Resource.CONSTRAINTS, id); }

    @GetMapping("/faculty/{id}/qualifications")
    public List<FacultyQualificationResponse> qualifications(@PathVariable String id) {
        return service.qualificationsAs(id);
    }

    @PutMapping("/faculty/{id}/qualifications")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setQualifications(@PathVariable String id, @Valid @RequestBody QualificationUpdateRequest update) {
        service.setQualifications(id, update.courseIds() == null ? List.of() : update.courseIds());
    }

    @GetMapping("/substitution_eligibility")
    public List<Map<String, Object>> listSubstitutionEligibility() {
        return service.list(AdminEntityService.Resource.SUBSTITUTION_ELIGIBILITY);
    }

    @GetMapping("/substitution_eligibility/{id}")
    public Map<String, Object> getSubstitutionEligibility(@PathVariable String id) {
        return service.get(AdminEntityService.Resource.SUBSTITUTION_ELIGIBILITY, id);
    }

    @PostMapping("/substitution_eligibility")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createSubstitutionEligibility(@Valid @RequestBody AdminEntityRequest body) {
        return service.create(AdminEntityService.Resource.SUBSTITUTION_ELIGIBILITY, body.fields());
    }

    @PutMapping("/substitution_eligibility/{id}")
    public Map<String, Object> updateSubstitutionEligibility(@PathVariable String id,
                                                              @Valid @RequestBody AdminEntityRequest body) {
        return service.update(AdminEntityService.Resource.SUBSTITUTION_ELIGIBILITY, id, body.fields());
    }

    @DeleteMapping("/substitution_eligibility/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubstitutionEligibility(@PathVariable String id) {
        service.delete(AdminEntityService.Resource.SUBSTITUTION_ELIGIBILITY, id);
    }
}
