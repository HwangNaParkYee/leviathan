package com.example.leviathan.problem.db.entity;

import com.example.leviathan._common.domain.BaseTimeEntity;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Problem extends BaseTimeEntity {

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "member_id")
	private Member member;

	@Column(nullable = false)
    private String title;

    @Column(name = "question", columnDefinition = "TEXT")
    private String content;

    private String hint;

	@Column(nullable = false)
    private int lv;

	private Instant deletedAt;

    private Problem(final Member member, final String title, final String content, final String hint, final int lv) {
		this.member = member;
        this.title = title;
        this.content = content;
        this.hint = hint;
        this.lv = lv;
    }

	public static Problem create(final Member member, final String title, final String question, final String hint, final int lv) {
		return new Problem(member, title, question, hint, lv);
	}

    public static Problem fromGenerated(final GeneratedProblemResponse generated, final Member member) {
        return new Problem(member, generated.getTitle(), generated.getQuestion(), generated.getHint(), generated.getLevel());
    }

    public void update(final String title, final String content, final String hint, final int lv) {
		this.title = title;
		this.content = content;
		this.hint = hint;
		this.lv = lv;
    }

	public boolean isCreatedBy(final Member member) {
		return this.member != null && this.member.isSameMember(member);
	}

	public void deleteProblem() {
		deletedAt = Instant.now();
	}
}
