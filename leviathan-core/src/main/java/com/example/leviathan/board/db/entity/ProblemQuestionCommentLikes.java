package com.example.leviathan.board.db.entity;

import com.example.leviathan._common.domain.BaseTimeEntity;
import com.example.leviathan.member.db.entity.Member;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProblemQuestionCommentLikes extends BaseTimeEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "commentId")
    private ProblemQuestionComment comment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "memberId")
    private Member member;

    private ProblemQuestionCommentLikes(final ProblemQuestionComment comment, final Member member) {
        this.comment = comment;
        this.member = member;
    }

	public static ProblemQuestionCommentLikes create(final ProblemQuestionComment comment, final Member member) {
		return new ProblemQuestionCommentLikes(comment, member);
	}
}