package com.example.auth.service;

import com.example.auth.dto.response.AuthResponse;
import com.example.auth.entity.RefreshToken;
import com.example.auth.entity.Role;
import com.example.auth.entity.User;
import com.example.auth.repository.RefreshTokenRepository;
import com.example.auth.repository.UserRepository;
import com.example.auth.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.BDDMockito.given;

/** 토큰 갱신(refresh) 서비스 로직 테스트 */
@ExtendWith(MockitoExtension.class)
class AuthServiceRefreshTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private AuthenticationManager authenticationManager;
    @InjectMocks private AuthServiceImpl authService;

    private User user() {
        return User.builder().id(1L).email("t@e.com").name("홍길동").role(Role.USER).build();
    }

    @Test
    @DisplayName("유효한 리프레시 토큰이면 새 액세스 토큰 발급")
    void refresh_success() {
        RefreshToken stored = RefreshToken.builder().token("rt").user(user()).deviceId("dev-1")
                .expiresAt(LocalDateTime.now().plusDays(1)).build();
        given(jwtUtil.validateToken("rt")).willReturn(true);
        given(jwtUtil.isRefreshToken("rt")).willReturn(true);
        given(refreshTokenRepository.findByToken("rt")).willReturn(Optional.of(stored));
        given(jwtUtil.generateAccessToken("t@e.com", "USER")).willReturn("new-access");

        AuthResponse res = authService.refresh("rt");

        assertEquals("new-access", res.getAccessToken());
        assertEquals("rt", res.getRefreshToken());
        assertEquals("dev-1", res.getDeviceId());
    }

    @Test
    @DisplayName("null / 위조 / access 타입 토큰은 거부")
    void refresh_invalidToken() {
        assertThrows(IllegalArgumentException.class, () -> authService.refresh(null));

        given(jwtUtil.validateToken("bad")).willReturn(false);
        assertThrows(IllegalArgumentException.class, () -> authService.refresh("bad"));

        given(jwtUtil.validateToken("acc")).willReturn(true);
        given(jwtUtil.isRefreshToken("acc")).willReturn(false);
        assertThrows(IllegalArgumentException.class, () -> authService.refresh("acc"));
    }

    @Test
    @DisplayName("DB에 없는 토큰(로그아웃/폐기)은 거부")
    void refresh_notStored() {
        given(jwtUtil.validateToken("rt")).willReturn(true);
        given(jwtUtil.isRefreshToken("rt")).willReturn(true);
        given(refreshTokenRepository.findByToken("rt")).willReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> authService.refresh("rt"));
    }

    @Test
    @DisplayName("DB 만료 시각이 지난 토큰은 거부")
    void refresh_expired() {
        RefreshToken stored = RefreshToken.builder().token("rt").user(user()).deviceId("d")
                .expiresAt(LocalDateTime.now().minusMinutes(1)).build();
        given(jwtUtil.validateToken("rt")).willReturn(true);
        given(jwtUtil.isRefreshToken("rt")).willReturn(true);
        given(refreshTokenRepository.findByToken("rt")).willReturn(Optional.of(stored));
        assertThrows(IllegalArgumentException.class, () -> authService.refresh("rt"));
    }
}
