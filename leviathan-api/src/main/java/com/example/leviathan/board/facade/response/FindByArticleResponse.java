package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestion;

import java.time.Instant;

public record FindByArticleResponse(
        Long articleId,
        Long problemId,
        String title,
        String content,
        String code,
        String memberName,
        Long likes,
        Instant updateDate
) {
    public static FindByArticleResponse of(final ProblemQuestion problemQuestion, final Long likes) {
        return new FindByArticleResponse(
                problemQuestion.getId(),
                problemQuestion.getProblemId().getId(),
                problemQuestion.getTitle(),
                problemQuestion.getContent(),
                problemQuestion.getCode(),
                problemQuestion.getMemberId().getMemberId(),
                likes,
                problemQuestion.getUpdatedAt()
        );
    }
}
