package com.reactstart.code;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공통코드 API (프론트 shared/api/codes.ts). API 문서 어노테이션은 auth/AuthController.java 상단 참고.
 *   GET /codes/{groupCode}          전체 코드 (그리드에서 저장된 코드값을 이름으로 표시할 때)
 *   GET /codes/{groupCode}?useYn=Y  사용 중인 코드만 (검색조건·입력 콤보)
 */
@Tag(name = "공통코드", description = "업무 데이터의 코드 필드에는 코드값만 오므로, 화면은 이 API로 코드명을 받아 바꿔 표시한다")
@RestController
public class CodeController {

	private final CodeService codeService;

	public CodeController(CodeService codeService) {
		this.codeService = codeService;
	}

	/**
	 * @RequestParam(required = false): 쿼리스트링 ?useYn= 값. 없으면 null
	 * @Parameter: 경로·쿼리 파라미터의 문서 설명과 예시값 (record 필드는 @Schema)
	 */
	@Operation(summary = "그룹별 공통코드", description = "`useYn` 없이 호출하면 전체(그리드 표시용), `useYn=Y`면 사용 중인 코드만(검색조건·입력 콤보용)")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "404", description = "없는 코드그룹")
	@GetMapping("/codes/{groupCode}")
	public List<CodeItem> findCodes(
			@Parameter(description = "코드그룹 ID", example = "PR_STATUS") @PathVariable String groupCode,
			@Parameter(description = "Y면 사용 중인 코드만. 생략하면 전체", example = "Y") @RequestParam(required = false) String useYn) {
		return codeService.findCodes(groupCode, useYn);
	}
}
