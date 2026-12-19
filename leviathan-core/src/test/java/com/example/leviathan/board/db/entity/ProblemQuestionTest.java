package com.example.leviathan.board.db.entity;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class ProblemQuestionTest {

    private final Problem problem = Problem.create(null, "title", "question", "hint", 1);
    private final Member writer = memberWithId(1L);
    private final Member other = memberWithId(2L);

    @Test
    @DisplayName("게시글 작성자 확인")
    void article_IsWrittenBy() {
        ProblemQuestion problemQuestion = ProblemQuestion.create(problem, "title", "content", "code", writer);

        assertTrue(problemQuestion.isWrittenBy(writer));
        assertFalse(problemQuestion.isWrittenBy(other));
        assertFalse(problemQuestion.isWrittenBy(null));
    }

    @Test
    @DisplayName("댓글 작성자 확인 및 수정")
    void comment_EditByWriter() {
        ProblemQuestion problemQuestion = ProblemQuestion.create(problem, "title", "content", "code", writer);
        ProblemQuestionComment problemQuestionComment = ProblemQuestionComment.create(problemQuestion, writer, "content");

        assertTrue(problemQuestionComment.isWrittenBy(writer));
        assertFalse(problemQuestionComment.isWrittenBy(other));

        problemQuestionComment.edit("edited");

        assertEquals("edited", problemQuestionComment.getContent());
    }

    private Member memberWithId(final Long id) {
        Member member = Member.create("user" + id + "@test.com", "user" + id, "encrypted", "user" + id, null);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
