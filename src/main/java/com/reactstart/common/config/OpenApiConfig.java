package com.reactstart.common.config;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import com.reactstart.common.error.ErrorResponse;
import com.reactstart.common.security.LoginUser;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JavaType;

/**
 * API 문서 설정 (springdoc-openapi). **이 서버의 API 문서가 프론트와 맞추는 API 명세의 기준이다.**
 *
 * [동작] 첫 문서 요청 때 springdoc이 @RestController의 매핑·파라미터·반환 타입(record)을 읽어 OpenAPI 3 명세를 만든다.
 *   - 명세 JSON : http://localhost:8080/api/v3/api-docs     (프론트 타입·호출 코드 생성 도구가 읽는 파일)
 *   - Swagger UI: http://localhost:8080/api/swagger-ui.html (브라우저에서 보고 Try it out으로 바로 호출)
 *   - 운영(prod 프로필)에서는 application-prod.yml에서 둘 다 끈다.
 *
 * [문서 어노테이션] io.swagger.v3.oas.annotations 패키지. 코드 동작에는 영향이 없고 문서에만 쓰인다.
 *   @Tag(name, description)            컨트롤러 = 문서의 메뉴 그룹                    → 예: auth/AuthController
 *   @Operation(summary, description)   API 한 개의 제목·설명                           → 예: auth/AuthController
 *   @ApiResponse(responseCode, ...)    정상 외의 주요 응답(403, 409 등) 설명            → 예: purchase/request/PurchaseRequestController
 *   @SecurityRequirements              (값 없이) 로그인 없이 호출하는 API 표시          → 예: auth/AuthController
 *   @Schema(description, example, ...) record 필드 설명                                → 예: auth/LoginRequest
 *   @Parameter(description, example)   경로·쿼리 파라미터 설명                          → 예: code/CodeController
 *   @NotBlank·@Pattern 같은 검증 어노테이션은 따로 적지 않아도 필수·패턴으로 문서에 나온다.
 *
 * [프론트 코드 생성(orval 등) 대비] 아래 Bean이 자동으로 처리한다
 *   - operationId(함수·훅 이름이 됨) = <도메인><메서드명>                            → operationIdCustomizer
 *   - 응답 record 필드는 모두 필수. JSON에서 빠질 수 있는 필드만 requiredMode = NOT_REQUIRED → optionalFieldCollector, responseRequiredCustomizer
 */
@Configuration
public class OpenApiConfig {

	/** 아래 SecurityScheme 이름. Swagger UI의 Authorize 버튼에 이 이름으로 표시된다 */
	public static final String BEARER_AUTH = "bearerAuth";

	/** Swagger UI 그룹 표시 순서 (컨트롤러의 @Tag name). 새 컨트롤러는 여기에 넣지 않아도 맨 뒤에 나온다 */
	private static final List<String> TAG_ORDER = List.of("인증", "메뉴·즐겨찾기", "공통코드", "그리드 개인화", "품목", "구매요청");

	/*
	 * [static 블록] 클래스가 처음 로딩될 때 한 번 실행된다. springdoc 전역 설정은 문서를 만들기 전에 등록해야 해서 여기에 둔다.
	 */
	static {
		SpringDocUtils.getConfig()
				// @CurrentUser LoginUser 파라미터는 토큰에서 채우는 값이라 요청 파라미터가 아니다 → 문서에서 숨긴다
				// (addAnnotationsToIgnore(CurrentUser.class)는 default-flat-param-object 설정과 함께 쓰면 안 숨겨져서 타입으로 지정)
				.addRequestWrapperToIgnore(LoginUser.class);
	}

	/** 문서 첫 화면의 제목·설명과 인증 방식(JWT Bearer) */
	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("react-start API")
						.version("v1")
						.description(DESCRIPTION))
				.components(new Components()
						.addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")
								.description("POST /auth/login 응답의 accessToken 값 (앞에 'Bearer '는 붙이지 않는다)")))
				// 모든 API에 토큰이 필요하다고 표시. 로그인처럼 공개 API는 컨트롤러에서 @SecurityRequirements 로 뺀다
				.addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
	}

	/**
	 * 만들어진 명세를 마지막에 한 번 손본다 (OpenApiCustomizer: springdoc이 명세를 다 만든 뒤 호출하는 Bean)
	 *   1. 4xx·5xx 응답 본문을 모두 ErrorResponse { message } 로 표시 → 컨트롤러의 @ApiResponse에는 코드·설명만 쓰면 된다
	 *   2. 토큰이 필요한 API에 401 응답을 자동으로 추가
	 *   3. 응답 코드를 200, 204, 400, 401 ... 순서로 정렬
	 *   4. Swagger UI의 그룹(@Tag)을 TAG_ORDER 순서로 정렬 (없는 태그는 뒤에)
	 */
	@Bean
	public OpenApiCustomizer errorResponseCustomizer() {
		return openApi -> {
			if (openApi.getTags() != null) {
				List<Tag> tags = new ArrayList<>(openApi.getTags());
				tags.sort(Comparator.comparingInt(tag -> {
					int index = TAG_ORDER.indexOf(tag.getName());
					return index < 0 ? Integer.MAX_VALUE : index;
				}));
				openApi.setTags(tags);
			}

			// ErrorResponse record를 문서의 공통 스키마(components.schemas.ErrorResponse)로 등록 (true = OpenAPI 3.1 형식)
			ModelConverters.getInstance(true).read(ErrorResponse.class).forEach(openApi.getComponents()::addSchemas);
			Content errorContent = new Content().addMediaType("application/json",
					new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse")));

			openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
				ApiResponses responses = operation.getResponses();
				// security가 빈 목록이면 @SecurityRequirements 로 "토큰 없이 호출" 표시한 공개 API
				boolean needsToken = operation.getSecurity() == null || !operation.getSecurity().isEmpty();
				if (needsToken && !responses.containsKey("401")) {
					responses.addApiResponse("401", new ApiResponse().description("토큰이 없거나 만료됨 → 로그인 화면으로 이동"));
				}
				responses.forEach((code, response) -> {
					if (code.startsWith("4") || code.startsWith("5")) {
						response.setContent(errorContent);
					}
				});
				ApiResponses sorted = new ApiResponses();
				new TreeMap<>(responses).forEach(sorted::addApiResponse);
				operation.setResponses(sorted);
			}));
		};
	}

	/**
	 * operationId(API 하나의 고유 이름)를 "<도메인><메서드명>"으로 짓는다. 예) PurchaseRequestController.search → purchaseRequestSearch
	 *   - 프론트 코드 생성 도구(orval)는 operationId로 함수·훅 이름을 만든다 (purchaseRequestSearch → usePurchaseRequestSearch)
	 *   - springdoc 기본값은 메서드명 그대로라, search가 두 컨트롤러에 있으면 search_1 같은 뜻 없는 이름이 생긴다
	 *   - 메서드명에 도메인이 이미 들어 있으면 그대로 쓴다. 예) CodeController.findCodes → findCodes
	 *   - @Operation(operationId = "...")로 직접 적은 값이 있으면 그 값을 쓴다 (앱 전체에서 고유해야 함. OpenApiDocsTest가 검사)
	 * [OperationCustomizer] API(컨트롤러 메서드) 하나의 문서를 만들 때마다 호출된다. handlerMethod로 어느 클래스·메서드인지 알 수 있다.
	 */
	@Bean
	public OperationCustomizer operationIdCustomizer() {
		return (operation, handlerMethod) -> {
			io.swagger.v3.oas.annotations.Operation annotation =
					handlerMethod.getMethodAnnotation(io.swagger.v3.oas.annotations.Operation.class);
			if (annotation != null && !annotation.operationId().isBlank()) {
				return operation;
			}
			// ClassUtils.getUserClass: 스프링이 만든 프록시 클래스(XxxController$$SpringCGLIB…)여도 원래 클래스를 돌려준다
			String domain = ClassUtils.getUserClass(handlerMethod.getBeanType()).getSimpleName().replaceFirst("Controller$", "");
			String method = handlerMethod.getMethod().getName();
			boolean hasDomain = method.toLowerCase().contains(domain.toLowerCase());
			operation.setOperationId(hasDomain ? method : StringUtils.uncapitalize(domain) + StringUtils.capitalize(method));
			return operation;
		};
	}

	/** 스키마 이름 → JSON에서 빠질 수 있는 필드(@Schema(requiredMode = NOT_REQUIRED)). optionalFieldCollector가 채우고 responseRequiredCustomizer가 읽는다 */
	private final Map<String, Set<String>> optionalFields = new ConcurrentHashMap<>();

	/**
	 * record의 @Schema(requiredMode = NOT_REQUIRED) 필드를 스키마 이름별로 모아 둔다.
	 *   완성된 명세에서는 "아무것도 안 적음"과 "NOT_REQUIRED"가 똑같이 보여서, 자바 클래스를 볼 수 있는 이 단계에서 구분해 둔다.
	 * [ModelConverter] swagger가 자바 타입 하나를 스키마로 바꿀 때마다 호출된다. chain.next()로 기본 변환을 맡기고 결과를 받아 본다.
	 *   (필드 단위 PropertyCustomizer에는 record 필드의 어노테이션이 전달되지 않아 클래스 단위로 읽는다)
	 */
	@Bean
	public ModelConverter optionalFieldCollector() {
		return (type, context, chain) -> {
			Schema<?> schema = chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
			// 타입은 Class 또는 Jackson의 JavaType으로 들어온다 (List<…> 같은 제네릭은 record가 아니라 건너뜀)
			Class<?> javaClass = type.getType() instanceof Class<?> c ? c
					: type.getType() instanceof JavaType javaType ? javaType.getRawClass() : null;
			if (schema == null || javaClass == null || !javaClass.isRecord()) {
				return schema;
			}
			String name = schema.get$ref() != null ? refName(schema.get$ref()) : schema.getName();
			Set<String> optional = new HashSet<>();
			for (RecordComponent component : javaClass.getRecordComponents()) {
				// record 필드에 붙인 @Schema는 읽기 메서드(accessor)에도 복사되므로 거기서 읽는다
				io.swagger.v3.oas.annotations.media.Schema annotation =
						component.getAccessor().getAnnotation(io.swagger.v3.oas.annotations.media.Schema.class);
				if (annotation != null && annotation.requiredMode() == io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED) {
					optional.add(component.getName());
				}
			}
			if (name != null && !optional.isEmpty()) {
				optionalFields.put(name, optional);
			}
			return schema;
		};
	}

	/**
	 * 응답에만 쓰는 스키마(record)는 모든 필드를 필수(required)로 표시한다.
	 *   - 서버는 응답 필드를 빼지 않는다 (날짜도 값이 없으면 ''). 필수로 표시해야 생성된 프론트 타입이 prNo?: string 이 아니라 prNo: string 이 된다
	 *   - 예외: JSON에서 빠질 수 있는 필드(@JsonInclude(NON_NULL)인데 null)는 @Schema(requiredMode = NOT_REQUIRED) → 예: auth/LoginResponse, menu/MenuNode
	 *   - 요청에도 쓰는 스키마는 그대로 둔다 (요청의 필수는 @NotBlank·requiredMode = REQUIRED로 정한다)
	 */
	@Bean
	@SuppressWarnings("rawtypes") // swagger 모델의 Map<String, Schema>가 제네릭 없는 타입이라 경고를 끈다
	public OpenApiCustomizer responseRequiredCustomizer() {
		return openApi -> {
			Map<String, Schema> schemas = openApi.getComponents().getSchemas();
			if (schemas == null) {
				return;
			}
			Set<String> responseSchemas = new HashSet<>();
			Set<String> requestSchemas = new HashSet<>();
			openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
				if (operation.getResponses() != null) {
					operation.getResponses().values().forEach(response -> collectRefs(response.getContent(), schemas, responseSchemas));
				}
				if (operation.getRequestBody() != null) {
					collectRefs(operation.getRequestBody().getContent(), schemas, requestSchemas);
				}
				if (operation.getParameters() != null) {
					operation.getParameters().forEach(parameter -> collectRefs(parameter.getSchema(), schemas, requestSchemas));
				}
			}));
			responseSchemas.removeAll(requestSchemas);

			responseSchemas.forEach(name -> {
				Schema<?> schema = schemas.get(name);
				if (schema == null || schema.getProperties() == null) {
					return;
				}
				Set<String> optional = optionalFields.getOrDefault(name, Set.of());
				List<String> required = schema.getProperties().keySet().stream().filter(field -> !optional.contains(field)).toList();
				schema.setRequired(required.isEmpty() ? null : new ArrayList<>(required));
			});
		};
	}

	@SuppressWarnings("rawtypes")
	private static void collectRefs(Content content, Map<String, Schema> schemas, Set<String> found) {
		if (content != null) {
			content.values().forEach(media -> collectRefs(media.getSchema(), schemas, found));
		}
	}

	/** schema가 가리키는 components 스키마 이름을 하위 필드·배열 요소까지 따라가며 모은다 */
	@SuppressWarnings("rawtypes")
	private static void collectRefs(Schema<?> schema, Map<String, Schema> schemas, Set<String> found) {
		if (schema == null) {
			return;
		}
		if (schema.get$ref() != null) {
			String name = refName(schema.get$ref());
			if (found.add(name)) { // 처음 보는 스키마만 안쪽으로 들어간다 (MenuNode.children처럼 자기 자신을 가리켜도 무한반복 없음)
				collectRefs(schemas.get(name), schemas, found);
			}
		}
		collectRefs(schema.getItems(), schemas, found);
		if (schema.getProperties() != null) {
			schema.getProperties().values().forEach(property -> collectRefs(property, schemas, found));
		}
		for (List<Schema> composed : Arrays.asList(schema.getAllOf(), schema.getOneOf(), schema.getAnyOf())) {
			if (composed != null) {
				composed.forEach(part -> collectRefs(part, schemas, found));
			}
		}
		if (schema.getAdditionalProperties() instanceof Schema<?> extra) {
			collectRefs(extra, schemas, found);
		}
	}

	/** "#/components/schemas/Item" → "Item" */
	private static String refName(String ref) {
		return ref.substring(ref.lastIndexOf('/') + 1);
	}

	/** Swagger UI 첫 화면 설명 (Markdown). [텍스트 블록] """ ~ """ 사이는 줄바꿈 그대로 하나의 문자열이 된다 */
	private static final String DESCRIPTION = """
			사내 B2B 업무 시스템 백엔드 API. **이 문서가 프론트·백엔드가 맞추는 API 명세의 기준입니다.**

			### 호출해 보기 (로컬)
			1. **인증 › POST /auth/login** 을 펼쳐 *Try it out* → `{"userId": "user1", "password": "1111"}` 로 실행 (user1은 OTP 없음)
			2. 응답의 `accessToken` 값을 복사해 오른쪽 위 **Authorize** 에 붙여넣기
			3. 다른 API를 *Try it out* 으로 호출

			### 공통 규칙
			- 오류 응답 본문은 항상 `{ "message": "..." }` 입니다. message는 화면에 그대로 보여 주는 한국어 문장입니다.
			- **401**: 토큰이 없거나 만료됨 → 로그인 화면으로 이동. 액세스 토큰 유효시간은 8시간이고 갱신 토큰은 없습니다.
			- 날짜는 `'YYYY-MM-DD'` 문자열이고, 값이 없으면 `''`(빈 문자열)입니다.
			- 금액·수량은 소수가 있을 수 있는 숫자입니다.
			- 코드 필드(prStatus 등)는 공통코드 값만 보냅니다. 코드명은 **GET /codes/{groupCode}** 로 받아 화면에서 바꿔 표시합니다.
			""";
}
