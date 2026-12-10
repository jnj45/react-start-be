package com.reactstart.auth;

import com.reactstart.common.security.LoginUser;

/**
 * app_user 조회 결과 (서버 내부용. password가 있으므로 그대로 응답하지 않고 toAuthUser()로 바꿔서 보낸다)
 *
 * @param password 해시값 ({bcrypt}...)
 */
public record UserAccount(
		String userId,
		String password,
		String userName,
		String role,
		String deptName,
		boolean otpEnabled) {

	public AuthUser toAuthUser() {
		return new AuthUser(userId, userName, role, deptName);
	}

	public LoginUser toLoginUser() {
		return new LoginUser(userId, userName, deptName, role);
	}
}
