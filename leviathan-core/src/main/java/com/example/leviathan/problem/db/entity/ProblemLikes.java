package com.example.leviathan.problem.db.entity;

import com.example.leviathan._common.domain.BaseTimeEntity;
import com.example.leviathan.member.db.entity.Member;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProblemLikes extends BaseTimeEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problemId")
    private Problem problemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "memberId")
    private Member memberId;

    private ProblemLikes(final Problem problem, final Member member) {
        this.problemId = problem;
        this.memberId = member;
    }

	public static ProblemLikes create(final Problem problem, final Member member) {
		return new ProblemLikes(problem, member);
	}
}
