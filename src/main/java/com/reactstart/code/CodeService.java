package com.reactstart.code;

import java.util.List;
import com.reactstart.common.error.ApiException;
import com.reactstart.common.sql.SqlSearch;
import org.springframework.stereotype.Service;

/** 공통코드 조회 */
@Service
public class CodeService {

	private final CodeMapper codeMapper;

	public CodeService(CodeMapper codeMapper) {
		this.codeMapper = codeMapper;
	}

	public List<CodeItem> findCodes(String groupCode, String useYn) {
		if (!codeMapper.hasCodeGroup(groupCode)) {
			throw ApiException.notFound("없는 코드그룹입니다: " + groupCode);
		}
		return codeMapper.findCodes(groupCode, SqlSearch.exact(useYn));
	}
}
