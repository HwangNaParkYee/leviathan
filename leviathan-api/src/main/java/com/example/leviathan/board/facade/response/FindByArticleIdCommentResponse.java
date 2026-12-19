package com.example.leviathan.board.facade.response;

import com.example.leviathan.board.db.entity.ProblemQuestionComment;

import java.time.Instant;

public record FindByArticleIdCommentResponse(
        Long id,
        Long articleId,
        String memberId,
        String content,
        Instant createDate,
        Instant updateDate,
        long likeCount
) {
    public static FindByArticleIdCommentResponse of(final ProblemQuestionComment problemQuestionComment, final long likeCount) {
        return new FindByArticleIdCommentResponse(
                problemQuestionComment.getId(),
                problemQuestionComment.getProblemQuestionId().getId(),
                problemQuestionComment.getMemberId().getMemberId(),
                problemQuestionComment.getContent(),
                problemQuestionComment.getCreatedAt(),
                problemQuestionComment.getUpdatedAt(),
                likeCount
        );
    }
}
