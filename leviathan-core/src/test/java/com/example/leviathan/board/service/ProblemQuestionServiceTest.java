package com.example.leviathan.board.service;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.exception.BoardErrorCode;
import com.example.leviathan.board.exception.BoardException;

import com.example.leviathan.board.db.repository.ProblemQuestionRepository;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemQuestionServiceTest {

    @Mock
    private ProblemQuestionRepository problemQuestionRepository;

    @InjectMocks
    private ProblemQuestionService problemQuestionService;

    private final Problem problem = Problem.create(null, "title", "question", "hint", 1);
    private final Member writer = memberWithId(1L);
    private final Member other = memberWithId(2L);

    @Test
    @DisplayName("작성자는 게시글을 수정할 수 있다")
    void update_ByWriter() {
        ProblemQuestion problemQuestion = ProblemQuestion.create(problem, "title", "content", "code", writer);
        when(problemQuestionRepository.findById(10L)).thenReturn(Optional.of(problemQuestion));

        problemQuestionService.update(10L, writer, "newTitle", "newContent", "newCode");

        assertEquals("newTitle", problemQuestion.getTitle());
        assertEquals("newContent", problemQuestion.getContent());
    }

    @Test
    @DisplayName("작성자가 아니면 게시글을 수정/삭제할 수 없다")
    void updateAndDelete_ByOther() {
        ProblemQuestion problemQuestion = ProblemQuestion.create(problem, "title", "content", "code", writer);
        when(problemQuestionRepository.findById(10L)).thenReturn(Optional.of(problemQuestion));

        BoardException onUpdate = assertThrows(BoardException.class, () -> problemQuestionService.update(10L, other, "x", "x", "x"));
        BoardException onDelete = assertThrows(BoardException.class, () -> problemQuestionService.delete(10L, other));

        assertEquals(BoardErrorCode.ARTICLE_ACCESS_DENIED, onUpdate.getErrorCode());
        assertEquals(BoardErrorCode.ARTICLE_ACCESS_DENIED, onDelete.getErrorCode());

        assertEquals("title", problemQuestion.getTitle());
        verify(problemQuestionRepository, never()).delete(any());
    }

    private Member memberWithId(final Long id) {
        Member member = Member.create("user" + id + "@test.com", "user" + id, "encrypted", "user" + id, null);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
