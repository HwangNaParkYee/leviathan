package com.example.leviathan.review.db.entity;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.review.db.enums.AnswerVisibility;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {
    public static final Long RIGHT = 1L;
    public static final Long WRONG = 0L;

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problemId")
    private Problem problemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "memberId")
    private Member memberId;

    private String answer;

    private String commandHistoryPath;

    private LocalDateTime createDate;

    private Long isRight;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnswerVisibility visibility;

    public Review(final Problem problemId, final Member memberId, final String answer, final Long isRight) {
        this.memberId = memberId;
        this.problemId = problemId;
        this.answer = answer;
        this.createDate = LocalDateTime.now();
        this.isRight = isRight;
        this.visibility = AnswerVisibility.PRIVATE;
    }

    public void changeVisibility(final AnswerVisibility visibility) {
        this.visibility = visibility;
    }

    public boolean isAnswerPublic() {
        return visibility != null && visibility.allows(isCorrect());
    }

    public boolean isAnswerVisibleTo(final Member viewer) {
        return isAnswerPublic() || isSubmittedBy(viewer) || (viewer != null && viewer.isAdmin());
    }

    public boolean isSubmittedBy(final Member member) {
        return memberId != null && memberId.isSameMember(member);
    }

    public static Review submit(final Problem problem, final Member member, final String commandHistoryPath, final boolean correct) {
        Review review = new Review(problem, member, null, correct ? RIGHT : WRONG);
        review.commandHistoryPath = commandHistoryPath;
        return review;
    }

    public boolean hasCommandHistory() {
        return commandHistoryPath != null;
    }

    public boolean isCorrect() {
        return RIGHT.equals(isRight);
    }

    public static double correctRate(final long totalSubmissions, final long correctSubmissions) {
        if (totalSubmissions == 0) {
            return 0.0;
        }
        return ((double) correctSubmissions / totalSubmissions) * 100;
    }
}
