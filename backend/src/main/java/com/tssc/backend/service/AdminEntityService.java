package com.tssc.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Whitelisted resource service for the existing admin entity editor.
 */
@Service
public class AdminEntityService {
    public enum Resource {INSTITUTIONS, DEPARTMENTS, PROGRAMS, SECTIONS, ROOMS, COURSES, SECTION_COURSES, FACULTY, TIME_SLOTS, CONSTRAINTS}

    private final Map<Resource, JpaRepository> repositories = new EnumMap<>(Resource.class);
    private final Map<Resource, Class<?>> entityTypes = new EnumMap<>(Resource.class);
    private final ObjectMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();
    private final FacultyQualificationRepository qualificationRepository;
    private final CourseRepository courseRepository;
    private final FacultyRepository facultyRepository;

    public AdminEntityService(InstitutionRepository institutions, DepartmentRepository departments, ProgramRepository programs, SectionRepository sections, RoomRepository rooms, CourseRepository courses, SectionCourseRepository sectionCourses, FacultyRepository faculty, TimeSlotRepository slots, SchedulingConstraintRepository constraints, FacultyQualificationRepository qualificationRepository, ObjectMapper mapper, PasswordEncoder passwordEncoder) {
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.qualificationRepository = qualificationRepository;
        this.courseRepository = courses;
        this.facultyRepository = faculty;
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
    }

    private void register(Resource r, JpaRepository repo, Class<?> entity) {
        repositories.put(r, repo);
        entityTypes.put(r, entity);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Resource r) {
        return repositories.get(r).findAll().stream().map(this::toMap).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(Resource r, String id) {
        Object entity = repositories.get(r).findById(id).orElse(null);
        if (entity == null) throw new NoSuchElementException("Resource not found");
        return toMap(entity);
    }

    @Transactional
    public Map<String, Object> create(Resource r, Map<String, Object> input) {
        Map<String, Object> values = new HashMap<>(input);
        values.remove("id");
        applyDefaults(r, values);
        String plainPasskey = values.remove("passkey") instanceof String s ? s : null;
        Object entity = mapper.convertValue(values, entityTypes.get(r));
        setId(entity, UUID.randomUUID().toString());
        if (r == Resource.SECTIONS)
            setPasskey(entity, plainPasskey == null || plainPasskey.isBlank() ? randomPasskey() : plainPasskey);
        entity = repositories.get(r).save(entity);
        return toMap(entity);
    }

    @Transactional
    public Map<String, Object> update(Resource r, String id, Map<String, Object> input) {
        JpaRepository repo = repositories.get(r);
        Object entity = repo.findById(id).orElse(null);
        if (entity == null) throw new NoSuchElementException("Resource not found");
        Map<String, Object> values = new HashMap<>(input);
        values.remove("id");
        Object passkey = values.remove("passkey");
        try {
            mapper.updateValue(entity, values);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid resource fields");
        }
        if (r == Resource.SECTIONS && passkey instanceof String s && !s.isBlank()) setPasskey(entity, s);
        return toMap(repo.save(entity));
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
            v.putIfAbsent("passkey", "");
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
        if (r == Resource.DEPARTMENTS || r == Resource.ROOMS || r == Resource.FACULTY || r == Resource.TIME_SLOTS || r == Resource.CONSTRAINTS || r == Resource.INSTITUTIONS) {
            if (r != Resource.INSTITUTIONS && !v.containsKey("institution_id")) {
                var first = repositories.get(Resource.INSTITUTIONS).findAll().stream().findFirst().orElse(null);
                if (first == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Create an institution first");
                v.put("institution_id", ((InstitutionEntity) first).getId());
            }
        }
        v.putIfAbsent("created_at", LocalDateTime.now());
    }

    private void setPasskey(Object e, String key) {
        try {
            e.getClass().getMethod("setPasskeyHash", String.class).invoke(e, passwordEncoder.encode(key));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String randomPasskey() {
        byte[] b = new byte[6];
        random.nextBytes(b);
        return HexFormat.of().formatHex(b);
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
