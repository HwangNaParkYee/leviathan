package com.example.leviathan.problem.controller.request;

import io.swagger.v3.oas.annotations.media.Schema;

public record RunProblemRequest(
        Long problemId,
        @Schema(description = "컨테이너에서 실행할 명령어")
        String answer,
        @Schema(description = "사용자가 입력한 명령어 원문. 제출 기록에 남길 명령어 기록에 추가되며, 비어 있으면 기록하지 않습니다.")
        String typedCommand
) {
}
