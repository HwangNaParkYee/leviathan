package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.problem.db.entity.Problem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemEnvironmentServiceTest {

    private static final String STORAGE_PATH = "problems/12/v1/";
    private static final String DRAFT_PATH = "drafts/task-1/";

    @Mock
    private ProblemVerificationService problemVerificationService;

    @Mock
    private ProblemFileStorage problemFileStorage;

    @InjectMocks
    private ProblemEnvironmentService problemEnvironmentService;

    private Problem problem;

    @BeforeEach
    void setUp() {
        problem = Problem.create(null, "title", "question", "hint", 1);
        ReflectionTestUtils.setField(problem, "id", 12L);
    }

    @Test
    @DisplayName("초안은 작업 ID 경로에 세 파일로 저장한다")
    void saveDraft() {
        GeneratedProblemResponse generated =
                new GeneratedProblemResponse("title", "question", "hint", 1, "FROM ubuntu", "exit 3", "touch a.txt");

        problemEnvironmentService.saveDraft("task-1", generated);

        verify(problemFileStorage).save(DRAFT_PATH, "Dockerfile", "FROM ubuntu");
        verify(problemFileStorage).save(DRAFT_PATH, "verify.sh", "exit 3");
        verify(problemFileStorage).save(DRAFT_PATH, "solution.sh", "touch a.txt");
    }

    @Test
    @DisplayName("확정하면 초안 파일을 문제 ID와 버전 경로로 복사하고 문제에 경로를 기록한다")
    void publishDraft() {
        when(problemFileStorage.read(DRAFT_PATH, "Dockerfile")).thenReturn("FROM ubuntu");
        when(problemFileStorage.read(DRAFT_PATH, "verify.sh")).thenReturn("exit 3");
        when(problemFileStorage.read(DRAFT_PATH, "solution.sh")).thenReturn("touch a.txt");

        problemEnvironmentService.publishDraft("task-1", problem);

        assertEquals(STORAGE_PATH, problem.getStoragePath());
        assertEquals(1, problem.getEnvironmentVersion());
        verify(problemFileStorage).save(STORAGE_PATH, "Dockerfile", "FROM ubuntu");
        verify(problemFileStorage).save(STORAGE_PATH, "verify.sh", "exit 3");
        verify(problemFileStorage).save(STORAGE_PATH, "solution.sh", "touch a.txt");
        verify(problemFileStorage, never()).deleteDirectory(any());
    }

    @Test
    @DisplayName("초안을 버리면 초안 경로를 통째로 지운다")
    void discardDraft() {
        problemEnvironmentService.discardDraft("task-1");

        verify(problemFileStorage).deleteDirectory(DRAFT_PATH);
    }

    @Test
    @DisplayName("저장 경로가 있으면 저장소에서 채점 스크립트를 읽는다")
    void getVerifyScript_FromStorage() {
        problem.registerEnvironment();
        when(problemFileStorage.read(STORAGE_PATH, "verify.sh")).thenReturn("exit 3");

        assertEquals("exit 3", problemEnvironmentService.getVerifyScript(problem));
        verifyNoInteractions(problemVerificationService);
    }

    @Test
    @DisplayName("저장 경로가 없는 기존 문제는 DB에 저장된 채점 스크립트를 쓴다")
    void getVerifyScript_Legacy() {
        when(problemVerificationService.getScript(problem)).thenReturn("legacy");

        assertEquals("legacy", problemEnvironmentService.getVerifyScript(problem));
        verifyNoInteractions(problemFileStorage);
    }

    @Test
    @DisplayName("폐기하면 문제의 저장 경로를 통째로 지운다")
    void discard() {
        problem.registerEnvironment();

        problemEnvironmentService.discard(problem);

        verify(problemFileStorage).deleteDirectory(STORAGE_PATH);
    }

    @Test
    @DisplayName("저장 경로가 없는 문제는 폐기할 파일이 없다")
    void discard_NothingStored() {
        problemEnvironmentService.discard(problem);

        verifyNoInteractions(problemFileStorage);
    }

    @Test
    @DisplayName("초안 경로 아래의 디렉터리 이름을 초안 작업 ID로 돌려준다")
    void findDraftIds() {
        when(problemFileStorage.listDirectories("drafts/")).thenReturn(List.of("task-1", "task-2"));

        assertEquals(List.of("task-1", "task-2"), problemEnvironmentService.findDraftIds());
    }
}
