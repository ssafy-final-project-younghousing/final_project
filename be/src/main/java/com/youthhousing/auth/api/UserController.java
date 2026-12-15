package com.youthhousing.auth.api;

import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.application.UserService;
import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 공통 Auth · 내 정보. 설계 원본은 static/openapi/feat3-feat4.yaml의 Users 태그. */
@Tag(name = "Users", description = "로그인한 사용자 본인의 정보")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(operationId = "getMe", summary = "내 정보 조회", description = """
            Access 토큰의 사용자 정보를 돌려줍니다. 앱 시작 때 refresh 다음에 불러 로그인 상태와 상단 프로필을 채웁니다.
            탈퇴한 사용자는 토큰이 아직 만료되지 않았어도 401입니다.""")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED: 토큰이 없거나 만료·위조되었거나, 탈퇴한 사용자", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping("/me")
    public ApiEnvelope<UserProfile> getMe(@AuthUserId Long userId) {
        return ApiEnvelope.ok(userService.getMe(userId));
    }
}