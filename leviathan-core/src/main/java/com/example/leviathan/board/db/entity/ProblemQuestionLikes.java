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
public class ProblemQuestionLikes extends BaseTimeEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "articleId")
    private ProblemQuestion problemQuestion;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "memberId")
    private Member member;

    private ProblemQuestionLikes(final ProblemQuestion problemQuestion, final Member member) {
        this.problemQuestion = problemQuestion;
        this.member = member;
    }

	public static ProblemQuestionLikes create(final ProblemQuestion problemQuestion, final Member member) {
		return new ProblemQuestionLikes(problemQuestion, member);
	}
}
