package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestionComment;

import java.time.Instant;

public record SaveCommentResponse(
        Long id,
        String content,
        Long articleId,
        String memberId,
        Instant createdAt
) {
    public static SaveCommentResponse from(final ProblemQuestionComment problemQuestionComment) {
        return new SaveCommentResponse(
                problemQuestionComment.getId(),
                problemQuestionComment.getContent(),
                problemQuestionComment.getProblemQuestionId().getId(),
                problemQuestionComment.getMemberId().getMemberId(),
                problemQuestionComment.getCreatedAt()
        );
    }
}
