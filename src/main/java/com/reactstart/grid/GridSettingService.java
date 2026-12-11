package com.reactstart.grid;

import com.reactstart.common.error.ApiException;
import com.reactstart.common.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.NullNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 그리드 개인화 설정 (사용자별 열 너비·순서·숨김)
 *
 * layout 내용(GridLayoutSetting[])은 프론트 shared/grid/gridLayout.ts 가 해석한다.
 * 서버는 "배열인지"만 확인하고 JSON 그대로 저장·반환한다 → 프론트가 형식을 바꿔도 서버 수정이 필요 없다.
 *
 * [Jackson 3] JSON 라이브러리 (Spring Boot 4 기본). 패키지는 tools.jackson.*
 *   JsonNode: 정해진 record 없이 JSON을 트리(객체·배열·값)로 다루는 타입
 */
@Service
public class GridSettingService {

	private static final int GRID_ID_LENGTH_MAX = 200;

	private final GridSettingMapper gridSettingMapper;
	private final JsonMapper jsonMapper;

	public GridSettingService(GridSettingMapper gridSettingMapper, JsonMapper jsonMapper) {
		this.gridSettingMapper = gridSettingMapper;
		this.jsonMapper = jsonMapper;
	}

	/** 저장된 설정 { layout: [...] }. 없으면 JSON null (프론트 useGridSettings가 기본 배치 사용) */
	public JsonNode findGridSetting(LoginUser user, String gridId) {
		String layoutJson = gridSettingMapper.findLayout(user.userId(), gridId);
		if (layoutJson == null) {
			return NullNode.getInstance();
		}
		ObjectNode settings = jsonMapper.createObjectNode();
		settings.set("layout", jsonMapper.readTree(layoutJson));
		return settings;
	}

	@Transactional
	public void save(LoginUser user, String gridId, JsonNode body) {
		JsonNode layout = body == null ? null : body.get("layout");
		if (layout == null || !layout.isArray() || gridId.length() > GRID_ID_LENGTH_MAX) {
			throw ApiException.badRequest("그리드 설정 형식이 올바르지 않습니다.");
		}
		gridSettingMapper.saveLayout(user.userId(), gridId, jsonMapper.writeValueAsString(layout));
	}

	@Transactional
	public void reset(LoginUser user, String gridId) {
		gridSettingMapper.deleteLayout(user.userId(), gridId);
	}
}
