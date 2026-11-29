package com.tssc.backend.service;

import com.tssc.backend.dto.request.SectionAccessStatusRequest;
import com.tssc.backend.dto.response.IssuedSectionCredentialResponse;
import com.tssc.backend.dto.response.SectionCredentialResponse;
import com.tssc.backend.entity.DepartmentEntity;
import com.tssc.backend.entity.ProgramEntity;
import com.tssc.backend.entity.SectionEntity;
import com.tssc.backend.repository.DepartmentRepository;
import com.tssc.backend.repository.ProgramRepository;
import com.tssc.backend.repository.SectionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SectionCredentialService {
    private static final Pattern FINAL_LETTER = Pattern.compile("([A-Za-z])\\s*$");
    private final SectionRepository sections;
    private final ProgramRepository programs;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwords;
    private final CredentialGenerator credentials;

    public SectionCredentialService(SectionRepository sections, ProgramRepository programs,
                                    DepartmentRepository departments, PasswordEncoder passwords,
                                    CredentialGenerator credentials) {
        this.sections = sections;
        this.programs = programs;
        this.departments = departments;
        this.passwords = passwords;
        this.credentials = credentials;
    }

    @Transactional(readOnly = true)
    public List<SectionCredentialResponse> list() {
        return sections.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public IssuedSectionCredentialResponse create(String sectionId) {
        SectionEntity section = lockSection(sectionId);
        if (section.getPasskeyHash() != null && !section.getPasskeyHash().isBlank())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This section already has a passkey. Use Reset to issue a replacement.");
        if (section.getCode() == null || section.getCode().isBlank())
            section.setCode(generateCode(section));
        return issue(section);
    }

    @Transactional
    public IssuedSectionCredentialResponse reset(String sectionId) {
        SectionEntity section = lockSection(sectionId);
        if (section.getCode() == null || section.getCode().isBlank())
            section.setCode(generateCode(section));
        return issue(section);
    }

    @Transactional
    public SectionCredentialResponse setActive(String sectionId, boolean active) {
        SectionEntity section = lockSection(sectionId);
        section.setAccessActive(active);
        return toResponse(sections.save(section));
    }

    private SectionEntity lockSection(String id) {
        return sections.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student section not found."));
    }

    private IssuedSectionCredentialResponse issue(SectionEntity section) {
        String passkey = credentials.sectionPasskey();
        section.setPasskeyHash(passwords.encode(passkey));
        sections.saveAndFlush(section);
        return new IssuedSectionCredentialResponse(section.getId(), section.getName(), section.getCode(), passkey);
    }

    private String generateCode(SectionEntity section) {
        ProgramEntity program = programs.findById(section.getProgramId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Section program information is unavailable; update the academic record before generating credentials."));
        DepartmentEntity department = departments.findById(program.getDepartmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Section department information is unavailable; update the academic record before generating credentials."));
        String departmentCode = departmentCode(department.getName());
        int semester = section.getSemester() == null ? 1 : section.getSemester();
        int academicYear = Math.max(1, (semester + 1) / 2);
        String letter = sectionLetter(section.getName());
        String base = departmentCode + "-Y" + academicYear + "-" + letter;
        String candidate = base;
        int suffix = 2;
        while (sections.existsByCodeIgnoreCase(candidate)) candidate = base + "-" + suffix++;
        return candidate;
    }

    private String departmentCode(String name) {
        String[] words = name.trim().split("[^A-Za-z0-9]+");
        StringBuilder initials = new StringBuilder();
        for (String word : words) if (!word.isBlank()) initials.append(Character.toUpperCase(word.charAt(0)));
        if (words.length <= 1) {
            String letters = name.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
            return letters.substring(0, Math.min(5, letters.length()));
        }
        return initials.toString();
    }

    private String sectionLetter(String name) {
        Matcher matcher = FINAL_LETTER.matcher(name == null ? "" : name);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : "A";
    }

    private SectionCredentialResponse toResponse(SectionEntity section) {
        ProgramEntity program = programs.findById(section.getProgramId()).orElse(null);
        DepartmentEntity department = program == null ? null
                : departments.findById(program.getDepartmentId()).orElse(null);
        int semester = section.getSemester() == null ? 1 : section.getSemester();
        String year = "Year " + Math.max(1, (semester + 1) / 2);
        return new SectionCredentialResponse(section.getId(), section.getName(), section.getCode(),
                program == null ? "" : program.getName(), department == null ? "" : department.getName(),
                year, section.getSemester(), section.getStrength(), section.getBatchCount(),
                section.isAccessActive(), section.getPasskeyHash() != null && !section.getPasskeyHash().isBlank());
    }
}
