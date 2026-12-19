package com.example.leviathan.problem.db.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@Getter
@RequiredArgsConstructor
public enum ProblemGenerationFailureType {
    INVALID_PROMPT("요청하신 내용은 리눅스 실습 문제로 부적절합니다."),
    AI_API_ERROR("AI 호출 중 오류가 발생했습니다."),
    INVALID_AI_RESPONSE("AI가 올바른 형식의 문제를 만들지 못했습니다."),
    BUILD_FAILED("문제 실행 환경을 만드는 중 오류가 발생했습니다."),
    VERIFICATION_FAILED("생성된 문제가 풀이 검증을 통과하지 못했습니다."),
    SEND_FAILED("문제 생성 요청을 전달하지 못했습니다."),
    TIMEOUT("문제 생성 시간이 초과되었습니다."),
    UNKNOWN_ERROR("문제 생성 중 알 수 없는 오류가 발생했습니다.");

    private final String message;

    public static ProblemGenerationFailureType from(final String name) {
        return Arrays.stream(values())
                .filter(type -> type.name().equals(name))
                .findFirst()
                .orElse(UNKNOWN_ERROR);
    }
}
