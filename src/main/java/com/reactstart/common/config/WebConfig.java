package com.reactstart.common.config;

import com.reactstart.common.security.CurrentUserArgumentResolver;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 공통 설정과 공통 Bean.
 *
 * [@Configuration + @Bean] 직접 만든 객체를 Spring이 관리하는 Bean으로 등록한다.
 *   @Bean 메서드의 반환값이 Bean이 되고, 다른 클래스는 생성자 파라미터로 주입받는다.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	/** 업무 기준 시간대. "오늘"(구매요청일자, 납품기한 검증 등)은 서버 OS 시간대와 무관하게 한국 시간으로 계산한다 */
	public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Seoul");

	private final CurrentUserArgumentResolver currentUserArgumentResolver;

	public WebConfig(CurrentUserArgumentResolver currentUserArgumentResolver) {
		this.currentUserArgumentResolver = currentUserArgumentResolver;
	}

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(currentUserArgumentResolver);
	}

	/**
	 * 현재 시각. LocalDate.now() 대신 LocalDate.now(clock) 으로 쓰면 테스트에서 시각을 고정할 수 있다 (TotpTest 참고).
	 */
	@Bean
	public Clock clock() {
		return Clock.system(BUSINESS_ZONE);
	}
}
