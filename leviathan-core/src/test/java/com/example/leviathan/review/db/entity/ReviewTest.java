package com.example.leviathan.review.db.entity;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.review.db.enums.AnswerVisibility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class ReviewTest {

    private final Problem problem = Problem.create(null, "title", "question", "hint", 1);
    private final Member member = Member.create("test@test.com", "testUser", "encrypted", "tester", null);

    @Test
    @DisplayName("정답 제출은 isRight가 1이다")
    void submit_Correct() {
        Review review = Review.submit(problem, member, null, true);

        assertTrue(review.isCorrect());
        assertEquals(1L, review.getIsRight());
        assertNotNull(review.getCreateDate());
    }

    @Test
    @DisplayName("오답 제출은 isRight가 0이다")
    void submit_Wrong() {
        Review review = Review.submit(problem, member, null, false);

        assertFalse(review.isCorrect());
        assertEquals(0L, review.getIsRight());
    }

    @Test
    @DisplayName("제출 기록은 답안 대신 명령어 기록 경로를 가진다")
    void submit_CommandHistoryPath() {
        Review withHistory = Review.submit(problem, member, "submissions/abc/", true);
        Review withoutHistory = Review.submit(problem, member, null, true);

        assertTrue(withHistory.hasCommandHistory());
        assertEquals("submissions/abc/", withHistory.getCommandHistoryPath());
        assertNull(withHistory.getAnswer());
        assertFalse(withoutHistory.hasCommandHistory());
    }

    @Test
    @DisplayName("제출 직후 답안은 비공개다")
    void answer_PrivateByDefault() {
        assertFalse(Review.submit(problem, member, null, true).isAnswerPublic());
    }

    @Test
    @DisplayName("PUBLIC이면 정답 여부와 상관없이 공개된다")
    void answer_Public() {
        Review wrong = Review.submit(problem, member, null, false);
        wrong.changeVisibility(AnswerVisibility.PUBLIC);

        assertTrue(wrong.isAnswerPublic());
    }

    @Test
    @DisplayName("PUBLIC_IF_CORRECT이면 정답일 때만 공개된다")
    void answer_PublicIfCorrect() {
        Review correct = Review.submit(problem, member, null, true);
        Review wrong = Review.submit(problem, member, null, false);
        correct.changeVisibility(AnswerVisibility.PUBLIC_IF_CORRECT);
        wrong.changeVisibility(AnswerVisibility.PUBLIC_IF_CORRECT);

        assertTrue(correct.isAnswerPublic());
        assertFalse(wrong.isAnswerPublic());
    }

    @Test
    @DisplayName("비공개 답안은 제출자와 관리자에게만 보인다")
    void answer_VisibleToOwnerAndAdmin() {
        Member other = Member.create("other@test.com", "other", "encrypted", "other", null);
        Member admin = Member.createAdmin("admin", "encrypted");
        ReflectionTestUtils.setField(member, "id", 1L);
        ReflectionTestUtils.setField(other, "id", 2L);
        ReflectionTestUtils.setField(admin, "id", 3L);
        Review review = Review.submit(problem, member, null, true);

        assertTrue(review.isAnswerVisibleTo(member));
        assertTrue(review.isAnswerVisibleTo(admin));
        assertFalse(review.isAnswerVisibleTo(other));
        assertFalse(review.isAnswerVisibleTo(null));
    }

    @Test
    @DisplayName("정답률 계산")
    void correctRate() {
        assertEquals(0.0, Review.correctRate(0, 0));
        assertEquals(25.0, Review.correctRate(4, 1));
        assertEquals(100.0, Review.correctRate(3, 3));
    }
}
