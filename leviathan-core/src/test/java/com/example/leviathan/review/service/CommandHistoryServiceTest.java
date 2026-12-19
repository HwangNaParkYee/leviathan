package com.example.leviathan.review.service;

import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.example.leviathan.review.db.entity.Review;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommandHistoryServiceTest {

    private static final String FILE_NAME = "history.txt";

    @Mock
    private ProblemExecutionService problemExecutionService;

    @Mock
    private ProblemFileStorage problemFileStorage;

    @InjectMocks
    private CommandHistoryService commandHistoryService;

    private final Problem problem = Problem.create(null, "title", "question", "hint", 1);
    private final Member member = Member.create("test@test.com", "testUser", "encrypted", "tester", null);

    @Test
    @DisplayName("세션의 명령어 기록을 저장소에 올리고 경로를 돌려준다")
    void store() {
        when(problemExecutionService.findCommandHistory(member.getId())).thenReturn("ls\ntouch a.txt");

        String path = commandHistoryService.store(member);

        assertTrue(path.matches("submissions/[0-9a-f-]{36}/"));
        verify(problemFileStorage).save(path, FILE_NAME, "ls\ntouch a.txt");
    }

    @Test
    @DisplayName("명령어 기록이 없으면 저장하지 않는다")
    void store_NoHistory() {
        when(problemExecutionService.findCommandHistory(member.getId())).thenReturn(null);

        assertNull(commandHistoryService.store(member));

        verify(problemFileStorage, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("저장에 실패해도 예외를 던지지 않고 경로 없이 끝낸다")
    void store_StorageFailure() {
        when(problemExecutionService.findCommandHistory(member.getId())).thenReturn("ls");
        doThrow(new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED))
                .when(problemFileStorage).save(any(), eq(FILE_NAME), eq("ls"));

        assertNull(commandHistoryService.store(member));
    }

    @Test
    @DisplayName("경로가 있는 제출은 저장소에서 명령어 기록을 읽는다")
    void read() {
        Review review = Review.submit(problem, member, "submissions/abc/", true);
        when(problemFileStorage.read("submissions/abc/", FILE_NAME)).thenReturn("ls");

        assertEquals("ls", commandHistoryService.read(review));
    }

    @Test
    @DisplayName("이전 방식으로 제출한 기록은 저장된 답안을 그대로 돌려준다")
    void read_LegacyAnswer() {
        Review review = new Review(problem, member, "touch a.txt", Review.RIGHT);

        assertEquals("touch a.txt", commandHistoryService.read(review));
        verifyNoInteractions(problemFileStorage);
    }

    @Test
    @DisplayName("저장소에서 읽지 못하면 기록 없이 돌려준다")
    void read_StorageFailure() {
        Review review = Review.submit(problem, member, "submissions/abc/", true);
        when(problemFileStorage.read("submissions/abc/", FILE_NAME))
                .thenThrow(new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED));

        assertNull(commandHistoryService.read(review));
    }
}
