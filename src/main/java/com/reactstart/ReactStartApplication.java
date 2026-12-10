package com.reactstart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 애플리케이션 시작점. main()을 실행하면 내장 Tomcat 서버가 뜬다 (기본 http://localhost:8080/api).
 *
 * [Spring Boot 핵심]
 * - @SpringBootApplication: 이 클래스의 패키지(com.reactstart)와 하위 패키지를 스캔해서
 *   @Component/@Service/@RestController/@Configuration/@Mapper 가 붙은 클래스를 객체(Bean)로 만들어 관리한다.
 *   → 개발자는 new로 직접 만들지 않고, 생성자 파라미터로 "주입"받아 쓴다 (의존성 주입, DI. AuthService 참고).
 * - 라이브러리를 추가하면(build.gradle) 관련 설정이 자동으로 구성된다 (자동 설정, Auto-configuration).
 *   예) PostgreSQL 드라이버 + datasource 설정 → DB 커넥션 풀 자동 생성, MyBatis 스타터 → SqlSession 자동 생성
 * - @ConfigurationPropertiesScan: application.yml 의 app.* 설정을 읽는 레코드(JwtProperties 등)를 찾아 등록한다.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ReactStartApplication {

	public static void main(String[] args) {
		SpringApplication.run(ReactStartApplication.class, args);
	}
}
