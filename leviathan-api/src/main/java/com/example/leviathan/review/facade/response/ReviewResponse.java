package com.example.leviathan.review.facade.response;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.review.db.entity.Review;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long problemId,
        String memberId,
        String answer,
        LocalDateTime createDate,
        Long isRight
) {
    public static ReviewResponse from(final Review review) {
        return of(review, review.getAnswer());
    }

    public static ReviewResponse forPublic(final Review review) {
        return of(review, review.isAnswerPublic() ? review.getAnswer() : null);
    }

    public static ReviewResponse forViewer(final Review review, final Member viewer) {
        return of(review, review.isAnswerVisibleTo(viewer) ? review.getAnswer() : null);
    }

    private static ReviewResponse of(final Review review, final String answer) {
        return new ReviewResponse(
                review.getId(),
                review.getProblemId().getId(),
                review.getMemberId().getMemberId(),
                answer,
                review.getCreateDate(),
                review.getIsRight()
        );
    }
}
