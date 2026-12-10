package com.reactstart.auth;

import org.apache.ibatis.annotations.Mapper;

/**
 * 인증 관련 DB 접근 (MyBatis 매퍼)
 *
 * [MyBatis 매퍼 작성법]
 * - 인터페이스에 메서드만 선언하고 @Mapper를 붙이면, MyBatis가 구현 객체를 자동으로 만들어 Bean으로 등록한다.
 * - 실제 SQL은 resources/mapper/auth/AuthMapper.xml 에 있다. XML의 namespace = 이 인터페이스 전체 이름,
 *   각 SQL의 id = 메서드 이름으로 연결된다.
 * - 파라미터는 XML에서 #{이름}으로 쓴다. 이름은 메서드 파라미터 이름 그대로 (컴파일 옵션 -parameters 덕분에 @Param 생략 가능).
 *   파라미터가 record 하나면 #{필드이름}, 예) #{prName}
 * - 반환 타입: 한 건이면 record(없으면 null), 여러 건이면 List, INSERT/UPDATE/DELETE는 처리 건수(int) 또는 void
 * - 서비스에서 생성자로 주입받아 호출한다 (AuthService).
 */
@Mapper
public interface AuthMapper {

	/** 사용 중인 사용자. 없으면 null */
	UserAccount findUser(String userId);

	UserOtp findUserOtp(String userId);

	/** 등록 대기 비밀키 저장 (행이 없으면 만들고, 있으면 pending_secret만 변경) */
	void savePendingSecret(String userId, String pendingSecret);

	/**
	 * 비밀키를 정식 등록하고 사용한 step을 기록. 이미 같은(또는 이후) step을 쓴 적이 있으면 바꾸지 않고 0을 돌려준다
	 * → 같은 6자리를 두 번 쓰거나, 동시에 두 번 요청해도 한 번만 성공한다.
	 */
	int registerOtpSecret(String userId, String secret, long step);

	/** 유효한 신뢰 기기 건수 (0 또는 1) */
	int countValidTrustedDevice(String tokenHash, String userId);

	void insertTrustedDevice(String tokenHash, String userId, long ttlSeconds);

	void deleteExpiredOtpChallenges();

	void insertOtpChallenge(String otpToken, String userId, String setupSecret, long ttlSeconds);

	/** 진행 중인 OTP 인증. 같은 토큰으로 동시에 요청해도 차례로 처리되도록 행을 잠근다 (FOR UPDATE) */
	OtpChallenge findOtpChallengeForUpdate(String otpToken);

	void updateOtpAttempts(String otpToken, int attempts);

	void deleteOtpChallenge(String otpToken);
}
