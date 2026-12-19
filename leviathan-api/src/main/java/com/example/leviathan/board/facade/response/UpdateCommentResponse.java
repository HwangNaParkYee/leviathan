package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestionComment;

import java.time.Instant;

public record UpdateCommentResponse(
        Long id,
        Long articleId,
        String content,
        String memberId,
        Instant updatedAt
) {
    public static UpdateCommentResponse from(final ProblemQuestionComment problemQuestionComment) {
        return new UpdateCommentResponse(
                problemQuestionComment.getId(),
                problemQuestionComment.getProblemQuestionId().getId(),
                problemQuestionComment.getContent(),
                problemQuestionComment.getMemberId().getMemberId(),
                problemQuestionComment.getUpdatedAt()
        );
    }
}
