package com.recurringflex.user.service;

import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.model.User;
import com.recurringflex.user.repository.UserRepository;
import com.recurringflex.user.security.GoogleOAuth2Config;
import com.recurringflex.user.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleOAuth2ServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private UserService userService;

    @Test
    void googleClientRegistrationIncludesJwkSetUri() {
        GoogleOAuth2Config config = new GoogleOAuth2Config();
        ReflectionTestUtils.setField(config, "clientId", "client-id");
        ReflectionTestUtils.setField(config, "clientSecret", "client-secret");
        ReflectionTestUtils.setField(config, "redirectUri", "http://localhost:8080/login/oauth2/code/google");

        ClientRegistration registration = config.clientRegistrationRepository().findByRegistrationId("google");

        assertThat(registration.getProviderDetails().getJwkSetUri()).isEqualTo("https://www.googleapis.com/oauth2/v3/certs");
        assertThat(registration.getProviderDetails().getIssuerUri()).isEqualTo("https://accounts.google.com");
    }

    @Test
    void googleLoginCreatesLinkedAccountAndIssuesJwt() {
        when(userRepository.findByGoogleId("google-1")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-random-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(11L);
            return user;
        });
        when(jwtUtil.generateToken(11L, "alice", "USER")).thenReturn("google-jwt");

        AuthResponse response = userService.loginWithGoogle(
                "google-1", "Alice@Example.com", "Alice", "https://example.com/avatar.png");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getGoogleId()).isEqualTo("google-1");
        assertThat(saved.getProvider()).isEqualTo("GOOGLE");
        assertThat(saved.getPictureUrl()).isEqualTo("https://example.com/avatar.png");
        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(response.getToken()).isEqualTo("google-jwt");
        assertThat(response.getMessage()).isEqualTo("Google login successful");
    }

    @Test
    void googleLoginLinksExistingEmailAccount() {
        User existing = new User("alice", "alice@example.com", "encoded-password", "USER");
        existing.setId(7L);
        when(userRepository.findByGoogleId("google-1")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);
        when(jwtUtil.generateToken(7L, "alice", "USER")).thenReturn("google-jwt");

        AuthResponse response = userService.loginWithGoogle(
                "google-1", "alice@example.com", "Alice", "https://example.com/avatar.png");

        assertThat(existing.getGoogleId()).isEqualTo("google-1");
        assertThat(existing.getProvider()).isEqualTo("GOOGLE");
        assertThat(existing.getPictureUrl()).isEqualTo("https://example.com/avatar.png");
        assertThat(response.getUserId()).isEqualTo(7L);
    }

    @Test
    void googleLoginRejectsMissingIdentity() {
        assertThatThrownBy(() -> userService.loginWithGoogle(null, "a@b.com", "A", null))
                .hasMessage("Google account id is required");
        assertThatThrownBy(() -> userService.loginWithGoogle("google-1", null, "A", null))
                .hasMessage("Google account email is required");
    }
}
