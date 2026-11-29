package com.tssc.backend.auth.dev;

import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.RefreshToken;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminPasswordResetServiceTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final AdminPasswordResetService service =
            new AdminPasswordResetService(users, refreshTokens, passwordEncoder);

    @Test
    void resetsOnlyTheExistingAdminAndRevokesItsSessions() {
        String newPassword = "TeachingOnly42!";
        AppUser admin = new AppUser("admin@example.test", "old-hash", "ADMIN");
        RefreshToken first = new RefreshToken("first-token-hash", admin.getId(), Instant.now().plusSeconds(3600));
        RefreshToken second = new RefreshToken("second-token-hash", admin.getId(), Instant.now().plusSeconds(3600));
        when(users.countByRoleIgnoreCase("ADMIN")).thenReturn(1L);
        when(users.findByEmailIgnoreCaseForUpdate("admin@example.test")).thenReturn(Optional.of(admin));
        when(refreshTokens.findByUserIdAndRevokedAtIsNull(admin.getId())).thenReturn(List.of(first, second));

        int revokedCount = service.resetPassword("admin@example.test", newPassword);

        assertTrue(passwordEncoder.matches(newPassword, admin.getPasswordHash()));
        assertNotEquals("old-hash", admin.getPasswordHash());
        assertEquals(1, admin.getAuthVersion());
        assertTrue(first.isRevoked());
        assertTrue(second.isRevoked());
        assertEquals(2, revokedCount);
        verify(users).saveAndFlush(admin);
        verify(refreshTokens).saveAll(List.of(first, second));
    }

    @Test
    void rejectsAmbiguousAdminAccountsBeforeChangingAnyRecords() {
        when(users.countByRoleIgnoreCase("ADMIN")).thenReturn(2L);

        assertThrows(IllegalStateException.class,
                () -> service.resetPassword("admin@example.test", "TeachingOnly42!"));

        verify(users, never()).findByEmailIgnoreCaseForUpdate(anyString());
        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void rejectsMissingAdminWithoutChangingAnyRecords() {
        when(users.countByRoleIgnoreCase("ADMIN")).thenReturn(1L);
        when(users.findByEmailIgnoreCaseForUpdate("admin@example.test")).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.resetPassword("admin@example.test", "TeachingOnly42!"));

        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void rejectsNonAdminAccountWithoutChangingIt() {
        AppUser faculty = new AppUser("faculty@example.test", "old-hash", "FACULTY");
        when(users.countByRoleIgnoreCase("ADMIN")).thenReturn(1L);
        when(users.findByEmailIgnoreCaseForUpdate("faculty@example.test")).thenReturn(Optional.of(faculty));

        assertThrows(IllegalStateException.class,
                () -> service.resetPassword("faculty@example.test", "TeachingOnly42!"));

        assertEquals("old-hash", faculty.getPasswordHash());
        assertEquals(0, faculty.getAuthVersion());
        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void rejectsDisabledAdminWithoutChangingIt() {
        AppUser admin = new AppUser("admin@example.test", "old-hash", "ADMIN");
        admin.setEnabled(false);
        when(users.countByRoleIgnoreCase("ADMIN")).thenReturn(1L);
        when(users.findByEmailIgnoreCaseForUpdate("admin@example.test")).thenReturn(Optional.of(admin));

        assertThrows(IllegalStateException.class,
                () -> service.resetPassword("admin@example.test", "TeachingOnly42!"));

        assertEquals("old-hash", admin.getPasswordHash());
        assertEquals(0, admin.getAuthVersion());
        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void rejectsPasswordThatDoesNotMatchTheExistingPolicy() {
        assertThrows(IllegalArgumentException.class,
                () -> service.resetPassword("admin@example.test", "short"));

        verifyNoInteractions(users, refreshTokens);
    }
}
