package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestion;

public record SaveArticleResponse(
        Long problemId,
        String title,
        String content
) {
    public static SaveArticleResponse from(final ProblemQuestion problemQuestion) {
        return new SaveArticleResponse(
                problemQuestion.getProblemId().getId(),
                problemQuestion.getTitle(),
                problemQuestion.getContent()
        );
    }
}
