package com.example.auth.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** JwtUtil 단위 테스트: 토큰 생성/검증/타입 구분 */
class JwtUtilTest {

    private static final String SECRET =
            "4e6f7468696e6749734d6f72655365637572655468616e41476f6f644c6f6e675365637265744b6579466f724a574";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 60_000L, 600_000L);
    }

    @Test
    @DisplayName("액세스 토큰: 유효하고 type=access, 이메일/권한 추출 가능")
    void accessToken() {
        String token = jwtUtil.generateAccessToken("a@b.com", "USER");
        assertTrue(jwtUtil.validateToken(token));
        assertTrue(jwtUtil.isAccessToken(token));
        assertFalse(jwtUtil.isRefreshToken(token));
        assertEquals("a@b.com", jwtUtil.getEmailFromToken(token));
        assertEquals("USER", jwtUtil.getRoleFromToken(token));
    }

    @Test
    @DisplayName("리프레시 토큰은 type=refresh 이며 액세스 토큰으로 인정되지 않는다")
    void refreshTokenIsNotAccessToken() {
        String token = jwtUtil.generateRefreshToken("a@b.com");
        assertTrue(jwtUtil.validateToken(token));
        assertTrue(jwtUtil.isRefreshToken(token));
        assertFalse(jwtUtil.isAccessToken(token));
    }

    @Test
    @DisplayName("변조되었거나 빈 토큰은 검증 실패")
    void invalidTokens() {
        String token = jwtUtil.generateAccessToken("a@b.com", "USER");
        assertFalse(jwtUtil.validateToken(token + "x"));
        assertFalse(jwtUtil.validateToken("not-a-jwt"));
        assertFalse(jwtUtil.validateToken(""));
    }

    @Test
    @DisplayName("만료된 토큰은 검증 실패")
    void expiredToken() {
        JwtUtil expired = new JwtUtil(SECRET, -1000L, -1000L);
        assertFalse(expired.validateToken(expired.generateAccessToken("a@b.com", "USER")));
    }
}
