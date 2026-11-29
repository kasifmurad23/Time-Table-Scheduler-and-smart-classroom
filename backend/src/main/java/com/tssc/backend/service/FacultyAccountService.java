package com.tssc.backend.service;

import com.tssc.backend.auth.PasswordPolicy;
import com.tssc.backend.dto.response.FacultyAccountActionResponse;
import com.tssc.backend.dto.response.FacultyAccountResponse;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.DepartmentEntity;
import com.tssc.backend.entity.FacultyEntity;
import com.tssc.backend.entity.RefreshToken;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.DepartmentRepository;
import com.tssc.backend.repository.FacultyRepository;
import com.tssc.backend.repository.RefreshTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FacultyAccountService {
    private final FacultyRepository faculties;
    private final DepartmentRepository departments;
    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;

    public FacultyAccountService(FacultyRepository faculties, DepartmentRepository departments,
                                 AppUserRepository users, RefreshTokenRepository refreshTokens,
                                 PasswordEncoder passwords) {
        this.faculties = faculties;
        this.departments = departments;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public List<FacultyAccountResponse> list() {
        Map<String, List<AppUser>> accounts = new HashMap<>();
        for (AppUser user : users.findByRole("FACULTY")) {
            if (user.getFacultyId() != null)
                accounts.computeIfAbsent(user.getFacultyId(), key -> new ArrayList<>()).add(user);
        }
        return faculties.findAll().stream()
                .map(faculty -> toResponse(faculty, accounts.getOrDefault(faculty.getId(), List.of())))
                .toList();
    }

    @Transactional
    public FacultyAccountActionResponse create(String facultyId, String confirmedEmail, String password) {
        requireValidPassword(password);
        FacultyEntity faculty = faculties.findByIdForUpdate(facultyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Faculty record not found."));
        List<AppUser> linked = users.findByFacultyId(facultyId);
        if (!linked.isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A login account is already linked to this faculty record. Use Reset Password or resolve the existing account conflict.");
        String officialEmail = requireOfficialEmail(faculty);
        if (confirmedEmail == null || !officialEmail.equalsIgnoreCase(confirmedEmail.trim()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Confirm the current official college email shown on the faculty record.");
        if (faculties.existsByEmailIgnoreCaseAndIdNot(officialEmail, facultyId))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This email address is already assigned to another faculty record.");
        if (users.findByEmailIgnoreCase(officialEmail).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The faculty member's official email is already linked to another login account.");
        officialEmail = officialEmail.toLowerCase(Locale.ROOT);

        AppUser user = new AppUser(officialEmail, passwords.encode(password), "FACULTY");
        user.setFacultyId(facultyId);
        user.setMustChangePassword(false);
        user.setTemporaryPasswordUsed(false);
        user.setCredentialDeliveryPending(false);
        user.setEnabled(true);
        try {
            user = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This email address is already associated with a login account.");
        }

        return new FacultyAccountActionResponse(facultyId, officialEmail, "active", password,
                "Faculty login created. Share the credentials with the faculty member securely.");
    }

    @Transactional
    public FacultyAccountActionResponse resetPassword(String facultyId, String password) {
        requireValidPassword(password);
        FacultyEntity faculty = faculties.findByIdForUpdate(facultyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Faculty record not found."));
        List<AppUser> linked = users.findByFacultyId(facultyId);
        if (linked.size() != 1 || !"FACULTY".equals(linked.get(0).getRole()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, linked.isEmpty()
                    ? "This faculty record has no login account. Use Create Faculty Sign-in."
                    : "Multiple or mismatched login accounts are linked to this faculty record. Resolve the account conflict before resetting credentials.");
        String officialEmail = requireOfficialEmail(faculty).toLowerCase(Locale.ROOT);
        AppUser user = linked.get(0);
        if (!user.getEmail().equalsIgnoreCase(officialEmail))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The login email differs from the faculty record's official college email. Resolve the account conflict before resetting credentials.");

        user.setMustChangePassword(false);
        user.setTemporaryPasswordUsed(false);
        user.setCredentialDeliveryPending(false);
        user.setPasswordHash(passwords.encode(password));
        user.invalidateSessions();
        revokeRefreshTokens(user.getId());
        users.saveAndFlush(user);

        return new FacultyAccountActionResponse(facultyId, user.getEmail(),
                user.isEnabled() ? "active" : "deactivated", password,
                "Faculty password reset. Share the new credentials with the faculty member securely.");
    }

    @Transactional
    public FacultyAccountResponse setEnabled(String facultyId, boolean enabled) {
        FacultyEntity faculty = faculties.findByIdForUpdate(facultyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Faculty record not found."));
        List<AppUser> linked = users.findByFacultyId(facultyId);
        if (linked.size() != 1 || !"FACULTY".equals(linked.get(0).getRole()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This faculty record does not have exactly one linked faculty login account.");
        AppUser user = linked.get(0);
        if (enabled && user.isCredentialDeliveryPending())
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Reset the password through the manual credential workflow before enabling this account.");
        if (user.isEnabled() != enabled) {
            user.setEnabled(enabled);
            user.invalidateSessions();
            if (!enabled) revokeRefreshTokens(user.getId());
            users.save(user);
        }
        return toResponse(faculty, linked);
    }

    private void requireValidPassword(String password) {
        if (!PasswordPolicy.isValid(password))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be 12-128 characters and include uppercase, lowercase, a number, and a symbol.");
    }

    private String requireOfficialEmail(FacultyEntity faculty) {
        String address = faculty.getEmail() == null ? "" : faculty.getEmail().trim();
        if (address.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add the faculty member's official college email to the faculty record first.");
        return address;
    }

    private void revokeRefreshTokens(String userId) {
        for (RefreshToken token : refreshTokens.findByUserIdAndRevokedAtIsNull(userId)) {
            token.revoke();
            refreshTokens.save(token);
        }
    }

    private FacultyAccountResponse toResponse(FacultyEntity faculty, List<AppUser> linked) {
        String departmentName = faculty.getDepartmentId() == null ? ""
                : departments.findById(faculty.getDepartmentId()).map(DepartmentEntity::getName).orElse("");
        if (linked.size() > 1)
            return new FacultyAccountResponse(faculty.getId(), faculty.getName(), departmentName, faculty.getEmail(),
                    null, null, "duplicate_conflict", false, false, linked.size());
        if (linked.isEmpty())
            return new FacultyAccountResponse(faculty.getId(), faculty.getName(), departmentName, faculty.getEmail(),
                    null, null, "not_created", false, false, 0);
        AppUser user = linked.get(0);
        String status = user.isEnabled() ? "active" : "deactivated";
        return new FacultyAccountResponse(faculty.getId(), faculty.getName(), departmentName, faculty.getEmail(),
                user.getEmail(), user.getId(), status, user.isEnabled(), user.isMustChangePassword(), 1);
    }
}
