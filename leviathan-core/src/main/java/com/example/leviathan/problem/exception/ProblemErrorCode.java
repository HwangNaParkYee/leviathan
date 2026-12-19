package com.example.leviathan.problem.exception;

import com.example.leviathan.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProblemErrorCode implements ErrorCode {

    PROBLEM_NOT_FOUND("P-40401", "존재하지 않는 문제입니다."),
    PROBLEM_SESSION_NOT_FOUND("P-40405", "실행 중인 문제 풀이 세션이 없습니다."),
    PROBLEM_VERIFICATION_NOT_FOUND("P-40406", "채점 정보가 없는 문제입니다."),
    PROBLEM_EXECUTION_FAILED("P-50003", "문제 실행 중 오류가 발생했습니다."),
    PROBLEM_SOLUTION_VERIFICATION_FAILED("P-50004", "생성된 문제가 풀이 검증을 통과하지 못했습니다."),
    PROBLEM_FILE_STORAGE_FAILED("P-50005", "문제 파일을 저장하거나 읽는 중 오류가 발생했습니다."),
    PROBLEM_GENERATION_STORE_FAILED("P-50006", "문제 생성 요청을 저장하거나 읽는 중 오류가 발생했습니다."),
    PROBLEM_IMAGE_BUILD_FAILED("P-50007", "문제 환경 이미지를 빌드하는 중 오류가 발생했습니다."),
    PROBLEM_IMAGE_STORE_FAILED("P-50008", "문제 환경 이미지를 보관하는 중 오류가 발생했습니다."),
    PROBLEM_IMAGE_FETCH_FAILED("P-50009", "문제 환경 이미지를 가져오는 중 오류가 발생했습니다."),
    INVALID_PROMPT("P-40004", "요청하신 내용은 리눅스 실습 문제로 부적절합니다."),
    INVALID_PROBLEM_LEVEL("P-40007", "난이도는 1부터 5 사이여야 합니다."),
    INVALID_COMMAND("P-40011", "실행할 명령어를 입력해 주세요."),
    PROBLEM_GENERATION_NOT_FOUND("P-40408", "존재하지 않는 문제 생성 요청입니다."),
    PROBLEM_GENERATION_IN_PROGRESS("P-40909", "이미 생성 중인 문제가 있습니다."),
    PROBLEM_GENERATION_NOT_READY("P-40910", "확정할 수 있는 상태의 문제 생성 요청이 아닙니다."),
	PROBLEM_NOT_MINE("P-40101", "본인이 생성한 문제만 수정하거나 삭제할 수 있습니다.");

    private final String code;
    private final String message;
}
