package com.example.leviathan.problem.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.problem.controller.request.RunProblemRequest;
import com.example.leviathan.problem.controller.request.SaveProblemRequest;
import com.example.leviathan.problem.controller.request.SubmitProblemRequest;
import com.example.leviathan.problem.controller.request.UpdateProblemRequest;
import com.example.leviathan.problem.facade.response.FindByAllProblemResponse;
import com.example.leviathan.problem.facade.response.FindProblemResponse;
import com.example.leviathan.problem.facade.response.MyProblemResponse;
import com.example.leviathan.problem.facade.response.RunProblemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@Tag(name = "문제", description = "문제 API")
public interface ProblemApi {

	@Operation(summary = "문제 등록")
	@ApiResponse(responseCode = "200", description = "등록 성공")
	ResponseEntity<LeviathanResponse<Void>> saveProblem(
			@RequestBody final SaveProblemRequest dto,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "문제 단건 조회", description = "문제 ID로 조회합니다.")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않는 문제 (P-40401)", content = @Content)
	ResponseEntity<LeviathanResponse<FindProblemResponse>> findProblem(
			@Parameter(description = "문제 ID") @PathVariable final Long problemId);

	@Operation(summary = "문제 전체 조회", description = "모든 문제를 좋아요 수, 정답률과 함께 조회합니다.")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	ResponseEntity<LeviathanResponse<List<FindByAllProblemResponse>>> findByAllProblem();

	@Operation(summary = "문제 수정")
	@ApiResponse(responseCode = "200", description = "수정 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않는 문제 (P-40401)", content = @Content)
	@ApiResponse(responseCode = "401", description = "본인이 생성한 문제가 아님 (P-40101)", content = @Content)
	ResponseEntity<LeviathanResponse<Void>> updateProblem(
			@RequestBody final UpdateProblemRequest dto,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "문제 풀이 세션 시작", description = "문제 환경 컨테이너를 새로 만듭니다. 이미 세션이 있으면 지우고 다시 만듭니다. 세션은 30분 뒤 자동으로 종료됩니다.")
	@ApiResponse(responseCode = "200", description = "세션 시작 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않는 문제 (P-40401)", content = @Content)
	ResponseEntity<LeviathanResponse<Void>> startProblem(
			@Parameter(description = "문제 ID") @PathVariable final Long problemId,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "문제 풀이 세션 종료")
	@ApiResponse(responseCode = "200", description = "세션 종료 성공")
	ResponseEntity<LeviathanResponse<Void>> stopProblem(@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "명령어 실행", description = "세션 컨테이너에서 명령어를 실행하고 결과를 반환합니다. 채점은 하지 않지만, 바뀐 컨테이너 상태는 제출할 때 채점 대상이 됩니다. typedCommand는 세션의 명령어 기록에 추가되며 2,000자까지만 기록합니다.")
	@ApiResponse(responseCode = "200", description = "실행 결과")
	@ApiResponse(responseCode = "400", description = "실행할 명령어가 비어 있음 (P-40011)", content = @Content)
	@ApiResponse(responseCode = "404", description = "실행 중인 세션 없음 (P-40405)", content = @Content)
	ResponseEntity<LeviathanResponse<RunProblemResponse>> runProblem(
			@RequestBody final RunProblemRequest dto,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "풀이 제출", description = "풀이 세션 컨테이너의 현재 상태를 채점하고, 세션에서 입력한 명령어 기록과 함께 제출 기록을 남깁니다. 세션은 유지되므로 이어서 풀고 다시 제출할 수 있습니다.")
	@ApiResponse(responseCode = "200", description = "채점 결과")
	@ApiResponse(responseCode = "404", description = "존재하지 않는 문제 (P-40401), 실행 중인 세션 없음 (P-40405)", content = @Content)
	ResponseEntity<LeviathanResponse<String>> submitProblem(
			@RequestBody final SubmitProblemRequest dto,
			@Parameter(hidden = true) @LoginId final Long memberId);

	@Operation(summary = "문제 ID 전체 조회")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	ResponseEntity<LeviathanResponse<List<Long>>> getAllProblemIds();

	@Operation(summary = "내가 만든 문제 조회")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	@ApiResponse(responseCode = "404", description = "존재하지 않는 회원 (M-40401)", content = @Content)
	ResponseEntity<LeviathanResponse<List<MyProblemResponse>>> getMyProblems(
			@Parameter(hidden = true) @LoginId final Long memberId);
}
