package com.reactstart.auth;

/**
 * 로그인 사용자 정보 응답 (프론트 features/auth/types.ts 의 AuthUser)
 *
 * @param role ADMIN / USER
 */
public record AuthUser(String userId, String userName, String role, String deptName) {
}
