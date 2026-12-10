package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestion;

import java.time.Instant;

public record FindByProblemResponse(
        Long id,
        Long problemId,
        String title,
        String memberId,
        Instant updateDate,
        Long likes,
        Long commentNumbers
) {
    public static FindByProblemResponse of(final ProblemQuestion problemQuestion, final Long likes, final Long commentNumbers) {
        return new FindByProblemResponse(
                problemQuestion.getId(),
                problemQuestion.getProblemId().getId(),
                problemQuestion.getTitle(),
                problemQuestion.getMemberId().getMemberId(),
                problemQuestion.getUpdatedAt(),
                likes,
                commentNumbers
        );
    }
}
