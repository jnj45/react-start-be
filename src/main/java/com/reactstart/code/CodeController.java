package com.reactstart.code;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공통코드 API (프론트 shared/api/codes.ts)
 *   GET /codes/{groupCode}          전체 코드 (그리드에서 저장된 코드값을 이름으로 표시할 때)
 *   GET /codes/{groupCode}?useYn=Y  사용 중인 코드만 (검색조건·입력 콤보)
 */
@RestController
public class CodeController {

	private final CodeService codeService;

	public CodeController(CodeService codeService) {
		this.codeService = codeService;
	}

	/** @RequestParam(required = false): 쿼리스트링 ?useYn= 값. 없으면 null */
	@GetMapping("/codes/{groupCode}")
	public List<CodeItem> codes(@PathVariable String groupCode, @RequestParam(required = false) String useYn) {
		return codeService.codes(groupCode, useYn);
	}
}
