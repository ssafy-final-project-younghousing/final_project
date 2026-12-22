package com.youthhousing.auth.api;

import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.api.dto.UserProfileUpdateRequest;
import com.youthhousing.auth.application.UserService;
import com.youthhousing.auth.token.RefreshTokenCookies;
import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 공통 Auth · 내 정보. 설계 원본은 static/openapi/feat3-feat4.yaml의 Users 태그. */
@Tag(name = "Users", description = "로그인한 사용자 본인의 정보")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final RefreshTokenCookies refreshTokenCookies;

    public UserController(UserService userService, RefreshTokenCookies refreshTokenCookies) {
        this.userService = userService;
        this.refreshTokenCookies = refreshTokenCookies;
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

    @Operation(operationId = "updateMe", summary = "내 정보 수정", description = """
            닉네임을 바꿉니다. 앞뒤 공백을 지운 뒤 1~20자여야 합니다.
            바꾼 닉네임은 다음 로그인 때 카카오 닉네임으로 덮어쓰지 않습니다.""")
    @ApiResponse(responseCode = "200", description = "수정 성공. 바뀐 내 정보")
    @ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 닉네임이 비었거나 20자를 넘음 (fields[].field=nickname)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PatchMapping("/me")
    public ApiEnvelope<UserProfile> updateMe(@AuthUserId Long userId,
                                             @Valid @RequestBody UserProfileUpdateRequest request) {
        return ApiEnvelope.ok(userService.updateNickname(userId, request.nickname()));
    }

    @Operation(operationId = "withdraw", summary = "회원 탈퇴", description = """
            사용자를 탈퇴 처리하고 Refresh 토큰을 모두 무효화한 뒤 쿠키를 지웁니다.
            내 계약은 논리 삭제되고 대기 중인 알림은 취소됩니다. 같은 카카오 계정으로 다시 가입하면 새 회원이 됩니다.
            카카오 연결 끊기(unlink)는 Admin 키가 설정되면 추가합니다.""")
    @ApiResponse(responseCode = "204", description = "탈퇴 완료 (Set-Cookie로 refresh_token 만료)")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED: 토큰이 없거나 이미 탈퇴한 사용자", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@AuthUserId Long userId) {
        userService.withdraw(userId);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookies.clear().toString())
                .build();
    }
}
