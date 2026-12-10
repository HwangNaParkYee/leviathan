package com.example.leviathan.member.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.member.controller.request.LoginRequest;
import com.example.leviathan.member.controller.request.SignUpRequest;
import com.example.leviathan.member.facade.response.LoginResponse;
import com.example.leviathan.member.facade.response.MeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "회원", description = "회원 API")
public interface MemberApi {

	@Operation(summary = "회원가입")
	@ApiResponse(responseCode = "200", description = "가입 성공")
	@ApiResponse(responseCode = "400", description = "비밀번호 형식 오류 (A-400203)", content = @Content)
	@ApiResponse(responseCode = "409", description = "이미 사용 중인 회원 ID 또는 이메일 (A-409206)", content = @Content)
	ResponseEntity<LeviathanResponse<Void>> signUp(@RequestBody final SignUpRequest dto);

	@Operation(summary = "회원 탈퇴", description = "본인 또는 관리자만 탈퇴 처리할 수 있습니다.")
	@ApiResponse(responseCode = "200", description = "탈퇴 성공")
	@ApiResponse(responseCode = "400", description = "이미 탈퇴한 회원 (M-40005)", content = @Content)
	@ApiResponse(responseCode = "403", description = "권한 없음 (M-40306)", content = @Content)
	@ApiResponse(responseCode = "404", description = "존재하지 않는 회원 (M-40401)", content = @Content)
	ResponseEntity<LeviathanResponse<Void>> deleteMember(
			@Parameter(description = "탈퇴시킬 회원 ID") @PathVariable final Long targetMemberId,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "로그인", description = "성공하면 accessToken은 응답 본문으로, refreshToken은 HttpOnly 쿠키로 내려줍니다.")
	@ApiResponse(responseCode = "200", description = "로그인 성공")
	@ApiResponse(responseCode = "400", description = "아이디 또는 비밀번호 불일치 (M-40003)", content = @Content)
	ResponseEntity<LeviathanResponse<LoginResponse>> login(@RequestBody final LoginRequest dto);

	@Operation(summary = "토큰 재발급", description = "refreshToken 쿠키로 요청합니다. 두 토큰 모두 새로 발급됩니다.")
	@ApiResponse(responseCode = "200", description = "재발급 성공")
	@ApiResponse(responseCode = "401", description = "유효하지 않은 토큰 (A-401202)", content = @Content)
	ResponseEntity<LeviathanResponse<LoginResponse>> reissue(@Parameter(hidden = true) final String refreshToken);

	@Operation(summary = "로그아웃", description = "저장된 refreshToken을 폐기하고 쿠키를 만료시킵니다.")
	@ApiResponse(responseCode = "200", description = "로그아웃 성공")
	ResponseEntity<LeviathanResponse<Void>> logout(@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "로그인 상태 확인")
	@ApiResponse(responseCode = "200", description = "로그인 상태")
	@ApiResponse(responseCode = "401", description = "로그인하지 않음", content = @Content)
	ResponseEntity<LeviathanResponse<MeResponse>> getCurrentUser(
			@Parameter(hidden = true) @LoginId final Long memberId);
}
