package com.example.leviathan.problem.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.problem.controller.request.UserPromptRequest;
import com.example.leviathan.problem.facade.response.ProblemGenerationConfirmResponse;
import com.example.leviathan.problem.facade.response.ProblemGenerationStatusResponse;
import com.example.leviathan.problem.facade.response.ProblemGenerationTaskResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "AI 문제 생성", description = "프롬프트로 문제를 생성하는 API")
public interface PromptApi {

	@Operation(summary = "AI 문제 생성 요청", description = "문제 생성을 요청하고 작업 ID를 반환합니다. 생성 결과는 작업 상태 조회로 확인합니다. 확정하지 않은 이전 초안이 있으면 버리고 새로 생성합니다.")
	@ApiResponse(responseCode = "202", description = "요청 접수")
	@ApiResponse(responseCode = "400", description = "프롬프트가 비었거나 500자 초과 (P-40004), 난이도 범위 오류 (P-40007)", content = @Content)
	@ApiResponse(responseCode = "409", description = "이미 생성 중인 문제가 있음 (P-40909)", content = @Content)
	ResponseEntity<LeviathanResponse<ProblemGenerationTaskResponse>> savePromptProblem(
			@RequestBody final UserPromptRequest dto,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "AI 문제 생성 상태 조회", description = "PENDING이면 생성 중, READY이면 확정을 기다리는 초안(draft)이, COMPLETED이면 확정된 problemId가, FAILED이면 failureType과 failureMessage가 내려갑니다. 초안은 24시간 동안 보관됩니다.")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않거나 본인 요청이 아닌 작업 (P-40408)", content = @Content)
	ResponseEntity<LeviathanResponse<ProblemGenerationStatusResponse>> getProblemGeneration(
			@Parameter(description = "작업 ID") @PathVariable final String taskId,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "AI 문제 초안 확정", description = "READY 상태의 초안을 문제로 등록하고 problemId를 반환합니다.")
	@ApiResponse(responseCode = "201", description = "문제 등록 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않거나 본인 요청이 아닌 작업 (P-40408)", content = @Content)
	@ApiResponse(responseCode = "409", description = "초안이 준비되지 않았거나 이미 확정 처리 중 (P-40910)", content = @Content)
	ResponseEntity<LeviathanResponse<ProblemGenerationConfirmResponse>> confirmProblemGeneration(
			@Parameter(description = "작업 ID") @PathVariable final String taskId,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "AI 문제 생성 취소 및 초안 버리기", description = "생성 중인 요청을 취소하거나 확정하지 않은 초안을 버립니다.")
	@ApiResponse(responseCode = "200", description = "처리 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않거나 본인 요청이 아닌 작업 (P-40408)", content = @Content)
	ResponseEntity<LeviathanResponse<Void>> discardProblemGeneration(
			@Parameter(description = "작업 ID") @PathVariable final String taskId,
			@Parameter(hidden = true) @LoginId final Long memberId);
}
