package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestion;

import java.time.Instant;

public record FindByAllArticleResponse(
        Long id,
        String title,
        String memberId,
        Long problemId,
        Instant updateDate,
        Long likes,
        Long commentsNumber
) {
    public static FindByAllArticleResponse of(final ProblemQuestion problemQuestion, final Long likes, final Long commentsNumber) {
        return new FindByAllArticleResponse(
                problemQuestion.getId(),
                problemQuestion.getTitle(),
                problemQuestion.getMemberId().getMemberId(),
                problemQuestion.getProblemId().getId(),
                problemQuestion.getUpdatedAt(),
                likes,
                commentsNumber
        );
    }
}
