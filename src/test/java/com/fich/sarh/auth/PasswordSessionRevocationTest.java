package com.fich.sarh.auth;

import com.fich.sarh.auth.application.ports.output.persistence.RefreshTokenSpiPort;
import com.fich.sarh.auth.application.ports.output.persistence.UserSendEmailResetPasswordSpiPort;
import com.fich.sarh.auth.infrastructure.adapter.output.persistence.adapter.UserDetailPersistenceAdapter;
import com.fich.sarh.auth.infrastructure.adapter.output.persistence.entities.UserEntity;
import com.fich.sarh.auth.infrastructure.adapter.output.persistence.repository.RoleRepository;
import com.fich.sarh.auth.infrastructure.adapter.output.persistence.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordSessionRevocationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserSendEmailResetPasswordSpiPort emailService;

    @Mock
    private RefreshTokenSpiPort refreshTokenPort;

    private UserDetailPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new UserDetailPersistenceAdapter(
                userRepository, passwordEncoder, roleRepository, emailService, refreshTokenPort);
    }

    @Test
    void changePasswordRevokesAllRefreshTokens() {
        UserEntity user = UserEntity.builder()
                .id(7L)
                .email("user@example.com")
                .password("encoded")
                .mustChangePassword(true)
                .build();
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("current", "encoded")).thenReturn(true);

        boolean changed = adapter.changePassword(7L, "current", "newPassword");

        assertThat(changed).isTrue();
        assertThat(user.isMustChangePassword()).isFalse();
        verify(userRepository).save(user);
        verify(refreshTokenPort).revokeAllByUserId(eq(7L), any(Instant.class));
    }

    @Test
    void resetPasswordRevokesAllRefreshTokens() {
        UserEntity user = UserEntity.builder()
                .id(9L)
                .email("user@example.com")
                .password("encoded")
                .build();
        when(userRepository.findById(9L)).thenReturn(Optional.of(user));

        Optional<String> temporaryPassword = adapter.resetPasswordByAdmin(9L);

        assertThat(temporaryPassword).isPresent();
        assertThat(user.isMustChangePassword()).isTrue();
        verify(userRepository).save(user);
        verify(refreshTokenPort).revokeAllByUserId(eq(9L), any(Instant.class));
    }
}
