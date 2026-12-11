package com.reactstart.system.message;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** 메시지 자리 표시({0}, {1} ...) 치환 단위 테스트 (DB 없이) */
class MessageCacheTest {

	@Test
	void 자리_표시_순서대로_치환() {
		assertThat(MessageCache.format("{0}은(는) {1}자 이내로 입력하세요.", "구매요청명", 200))
				.isEqualTo("구매요청명은(는) 200자 이내로 입력하세요.");
		assertThat(MessageCache.format("{1} / {0} / {1}", "a", "b")).isEqualTo("b / a / b");
	}

	@Test
	void 값이_모자라거나_없으면_자리_표시_유지() {
		assertThat(MessageCache.format("{0}과 {1}", "하나")).isEqualTo("하나과 {1}");
		assertThat(MessageCache.format("{0}은(는) 필수값입니다.")).isEqualTo("{0}은(는) 필수값입니다.");
	}

	@Test
	void 작은따옴표와_특수문자_숫자의_원문_유지() {
		// MessageFormat과 달리 ' 를 지우지 않고, 숫자에 천 단위 쉼표를 넣지 않으며, 값의 $ \ 를 그대로 넣는다
		assertThat(MessageCache.format("Can't save {0}", 1234567)).isEqualTo("Can't save 1234567");
		assertThat(MessageCache.format("금액: {0}", "$100\\")).isEqualTo("금액: $100\\");
	}
}
