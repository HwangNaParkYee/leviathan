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
public class ProblemQuestionComment extends BaseTimeEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "articleId")
    private ProblemQuestion problemQuestionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "memberId")
    private Member memberId;

    private String content;

    private ProblemQuestionComment(final ProblemQuestion problemQuestion, final Member member, final String content) {
        this.problemQuestionId = problemQuestion;
        this.memberId = member;
        this.content = content;
    }

	public static ProblemQuestionComment create(final ProblemQuestion problemQuestion, final Member member, final String content) {
		return new ProblemQuestionComment(problemQuestion, member, content);
	}

    public boolean isWrittenBy(final Member member) {
        return memberId.isSameMember(member);
    }

    public void edit(final String content) {
        this.content = content;
    }
}
