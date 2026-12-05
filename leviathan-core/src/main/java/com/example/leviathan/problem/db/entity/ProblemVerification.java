package com.example.leviathan.problem.db.entity;

import com.example.leviathan._common.domain.BaseTimeEntity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProblemVerification extends BaseTimeEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_id", nullable = false, unique = true)
    private Problem problem;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String script;

    private ProblemVerification(final Problem problem, final String script) {
        this.problem = problem;
        this.script = script;
    }

    public static ProblemVerification create(final Problem problem, final String script) {
        return new ProblemVerification(problem, script);
    }
}
