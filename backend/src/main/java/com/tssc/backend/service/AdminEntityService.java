package com.tssc.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import com.tssc.backend.dto.response.FacultyQualificationResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Whitelisted resource service for the existing admin entity editor.
 */
@Service
public class AdminEntityService {
    public enum Resource {INSTITUTIONS, DEPARTMENTS, PROGRAMS, SECTIONS, ROOMS, COURSES, SECTION_COURSES, FACULTY, TIME_SLOTS, CONSTRAINTS, SUBSTITUTION_ELIGIBILITY}

    private final Map<Resource, JpaRepository> repositories = new EnumMap<>(Resource.class);
    private final Map<Resource, Class<?>> entityTypes = new EnumMap<>(Resource.class);
    private final ObjectMapper mapper;
    private final FacultyQualificationRepository qualificationRepository;
    private final CourseRepository courseRepository;
    private final FacultyRepository facultyRepository;
    private final AppUserRepository userRepository;
    private final InstitutionRepository institutionRepository;
    private final DepartmentRepository departmentRepository;

    public AdminEntityService(InstitutionRepository institutions, DepartmentRepository departments, ProgramRepository programs, SectionRepository sections,
                              RoomRepository rooms, CourseRepository courses, SectionCourseRepository sectionCourses, FacultyRepository faculty, TimeSlotRepository slots,
                              SchedulingConstraintRepository constraints, FacultyQualificationRepository qualificationRepository,
                              FacultySubstitutionEligibilityRepository substitutionEligibilityRepository,
                              AppUserRepository users, ObjectMapper mapper) {
        this.mapper = mapper;
        this.qualificationRepository = qualificationRepository;
        this.courseRepository = courses;
        this.facultyRepository = faculty;
        this.userRepository = users;
        this.institutionRepository = institutions;
        this.departmentRepository = departments;
        register(Resource.INSTITUTIONS, institutions, InstitutionEntity.class);
        register(Resource.DEPARTMENTS, departments, DepartmentEntity.class);
        register(Resource.PROGRAMS, programs, ProgramEntity.class);
        register(Resource.SECTIONS, sections, SectionEntity.class);
        register(Resource.ROOMS, rooms, RoomEntity.class);
        register(Resource.COURSES, courses, CourseEntity.class);
        register(Resource.SECTION_COURSES, sectionCourses, SectionCourseEntity.class);
        register(Resource.FACULTY, faculty, FacultyEntity.class);
        register(Resource.TIME_SLOTS, slots, TimeSlotEntity.class);
        register(Resource.CONSTRAINTS, constraints, SchedulingConstraintEntity.class);
        register(Resource.SUBSTITUTION_ELIGIBILITY, substitutionEligibilityRepository,
                FacultySubstitutionEligibilityEntity.class);
    }

    private void register(Resource r, JpaRepository repo, Class<?> entity) {
        repositories.put(r, repo);
        entityTypes.put(r, entity);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Resource r) {
        return repositories.get(r).findAll().stream().map(this::toMap).toList();
    }

    public <T> List<T> listAs(Resource resource, Class<T> responseType) {
        return list(resource).stream().map(row -> mapper.convertValue(row, responseType)).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(Resource r, String id) {
        Object entity = repositories.get(r).findById(id).orElse(null);
        if (entity == null) throw new NoSuchElementException("Resource not found");
        return toMap(entity);
    }

    public <T> T getAs(Resource resource, String id, Class<T> responseType) {
        return mapper.convertValue(get(resource, id), responseType);
    }

    @Transactional
    public Map<String, Object> create(Resource r, Map<String, Object> input) {
        Map<String, Object> values = new HashMap<>(input);
        values.remove("id");
        rejectGenericSectionCredentialFields(r, values);
        if (r == Resource.FACULTY) normalizeAndValidateFacultyEmail(values, null);
        applyDefaults(r, values);
        Object entity = mapper.convertValue(values, entityTypes.get(r));
        setId(entity, UUID.randomUUID().toString());
        if (r == Resource.DEPARTMENTS)
            validateDepartmentInstitution(((DepartmentEntity) entity).getInstitutionId());
        if (r == Resource.SUBSTITUTION_ELIGIBILITY)
            validateSubstitutionEligibility((FacultySubstitutionEligibilityEntity) entity);
        try {
            entity = r == Resource.FACULTY
                    ? repositories.get(r).saveAndFlush(entity)
                    : repositories.get(r).save(entity);
        } catch (DataIntegrityViolationException conflict) {
            if (r == Resource.FACULTY)
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This email address is already assigned to a faculty record or login account.");
            throw conflict;
        }
        return toMap(entity);
    }

    public <T> T createAs(Resource resource, Map<String, Object> input, Class<T> responseType) {
        return mapper.convertValue(create(resource, input), responseType);
    }

    @Transactional
    public Map<String, Object> update(Resource r, String id, Map<String, Object> input) {
        JpaRepository repo = repositories.get(r);
        Object entity = repo.findById(id).orElse(null);
        if (entity == null) throw new NoSuchElementException("Resource not found");
        Map<String, Object> values = new HashMap<>(input);
        values.remove("id");
        rejectGenericSectionCredentialFields(r, values);
        if (r == Resource.FACULTY && values.containsKey("email"))
            normalizeAndValidateFacultyEmail(values, id);
        try {
            mapper.updateValue(entity, values);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid resource fields");
        }
        if (r == Resource.DEPARTMENTS)
            validateDepartmentInstitution(((DepartmentEntity) entity).getInstitutionId());
        if (r == Resource.SUBSTITUTION_ELIGIBILITY)
            validateSubstitutionEligibility((FacultySubstitutionEligibilityEntity) entity);
        try {
            return toMap(r == Resource.FACULTY ? repo.saveAndFlush(entity) : repo.save(entity));
        } catch (DataIntegrityViolationException conflict) {
            if (r == Resource.FACULTY)
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This email address is already assigned to a faculty record or login account.");
            throw conflict;
        }
    }

    public <T> T updateAs(Resource resource, String id, Map<String, Object> input, Class<T> responseType) {
        return mapper.convertValue(update(resource, id, input), responseType);
    }

    @Transactional
    public void delete(Resource r, String id) {
        if (!repositories.get(r).existsById(id)) throw new NoSuchElementException("Resource not found");
        repositories.get(r).deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, String>> qualifications(String facultyId) {
        if (!facultyRepository.existsById(facultyId)) throw new NoSuchElementException("Faculty not found");
        return qualificationRepository.findByFacultyId(facultyId).stream().map(q -> Map.of("course_id", q.getCourseId())).toList();
    }

    public List<FacultyQualificationResponse> qualificationsAs(String facultyId) {
        return qualifications(facultyId).stream()
                .map(row -> new FacultyQualificationResponse(row.get("course_id"))).toList();
    }

    @Transactional
    public void setQualifications(String facultyId, List<String> courseIds) {
        if (!facultyRepository.existsById(facultyId)) throw new NoSuchElementException("Faculty not found");
        for (String id : courseIds)
            if (!courseRepository.existsById(id)) throw new NoSuchElementException("Course not found");
        qualificationRepository.deleteByFacultyId(facultyId);
        for (String courseId : new LinkedHashSet<>(courseIds)) {
            FacultyQualificationEntity q = new FacultyQualificationEntity();
            q.setFacultyId(facultyId);
            q.setCourseId(courseId);
            qualificationRepository.save(q);
        }
    }

    private void applyDefaults(Resource r, Map<String, Object> v) {
        if (r == Resource.SECTIONS) {
            v.putIfAbsent("batch_count", 1);
        }
        if (r == Resource.ROOMS) {
            v.putIfAbsent("room_type", "classroom");
            v.putIfAbsent("equipment_tags", List.of());
        }
        if (r == Resource.COURSES) {
            v.putIfAbsent("credits", 3);
            v.putIfAbsent("lab_required", false);
            v.putIfAbsent("is_elective", false);
        }
        if (r == Resource.FACULTY) v.putIfAbsent("max_weekly_load", 18);
        if (r == Resource.CONSTRAINTS) v.putIfAbsent("kind", "soft");
        if (r == Resource.DEPARTMENTS && !v.containsKey("institution_id"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an institution for this department.");
        if (r == Resource.ROOMS || r == Resource.FACULTY || r == Resource.TIME_SLOTS || r == Resource.CONSTRAINTS) {
            if (!v.containsKey("institution_id")) {
                var first = repositories.get(Resource.INSTITUTIONS).findAll().stream().findFirst().orElse(null);
                if (first == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Create an institution first");
                v.put("institution_id", ((InstitutionEntity) first).getId());
            }
        }
        v.putIfAbsent("created_at", LocalDateTime.now());
    }

    private void validateDepartmentInstitution(String institutionId) {
        if (institutionId == null || institutionId.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an institution for this department.");
        if (!institutionRepository.existsById(institutionId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The selected institution does not exist.");
    }

    private void validateSubstitutionEligibility(FacultySubstitutionEligibilityEntity eligibility) {
        FacultyEntity faculty = Optional.ofNullable(eligibility.getFacultyId())
                .flatMap(facultyRepository::findById)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an existing faculty member."));
        CourseEntity course = Optional.ofNullable(eligibility.getCourseId())
                .flatMap(courseRepository::findById)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an existing course."));
        DepartmentEntity courseDepartment = Optional.ofNullable(course.getDepartmentId())
                .flatMap(departmentRepository::findById)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "The selected course must belong to a department before substitute eligibility can be assigned."));
        if (faculty.getInstitutionId() == null
                || !faculty.getInstitutionId().equals(courseDepartment.getInstitutionId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Substitute faculty and course must belong to the same institution.");
        }
    }

    private void rejectGenericSectionCredentialFields(Resource resource, Map<String, Object> values) {
        if (resource != Resource.SECTIONS) return;
        if (values.containsKey("code") || values.containsKey("passkey")
                || values.containsKey("passkey_hash") || values.containsKey("access_active")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Section code, passkey, and access status must be managed through Section Access & Passkeys.");
        }
    }

    private void normalizeAndValidateFacultyEmail(Map<String, Object> values, String facultyId) {
        Object rawEmail = values.get("email");
        if (!(rawEmail instanceof String raw) || raw.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the faculty member's official email address.");
        String email = raw.trim().toLowerCase(Locale.ROOT);
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid faculty email address.");
        if (facultyId == null ? facultyRepository.existsByEmailIgnoreCase(email)
                : facultyRepository.existsByEmailIgnoreCaseAndIdNot(email, facultyId))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This email address is already assigned to another faculty record.");
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (facultyId == null || !facultyId.equals(user.getFacultyId()))
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This email address is already assigned to a login account.");
            FacultyEntity existing = facultyRepository.findById(facultyId).orElse(null);
            if (existing != null && !email.equals(existing.getEmail().trim().toLowerCase(Locale.ROOT)))
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The email for a faculty member with an existing login cannot be changed here.");
        });
        values.put("email", email);
    }

    private void setId(Object e, String id) {
        try {
            e.getClass().getMethod("setId", String.class).invoke(e, id);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Map<String, Object> toMap(Object entity) {
        Map<String, Object> row = mapper.convertValue(entity, Map.class);
        row.remove("passkey_hash");
        row.remove("password_hash");
        return row;
    }
}
