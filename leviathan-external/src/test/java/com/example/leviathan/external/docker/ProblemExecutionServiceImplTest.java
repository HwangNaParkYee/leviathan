package com.example.leviathan.external.docker;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.example.leviathan.external.docker.config.DockerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProblemExecutionServiceImplTest {

    private static final ExecutionResponse SUCCESS = new ExecutionResponse(0, "", "");
    private static final ExecutionResponse FAILURE = new ExecutionResponse(1, "", "");
    private static final List<String> INSPECT = List.of("docker", "image", "inspect", "problem-7");
    private static final ExecutionResponse CORRECT = new ExecutionResponse(3, "", "");
    private static final List<String> INSPECT_SESSION = List.of(
            "docker", "container", "inspect", "--format", "{{index .Config.Labels \"problem-id\"}}", "session-1");
    private static final List<String> VERIFY_IN_SESSION = List.of(
            "docker", "exec", "-i", "session-1", "timeout", "-k", "1", "10", "bash", "-s");

    @Mock
    private DockerCommandExecutor executor;

    @Mock
    private ProblemImageRegistry imageRegistry;

    @TempDir
    private Path buildPath;

    private ProblemExecutionServiceImpl service;

    @BeforeEach
    void setUp() {
        DockerProperties properties = new DockerProperties(
                buildPath.toString(), Duration.ofMinutes(30), Duration.ofSeconds(60),
                Duration.ofSeconds(10), Duration.ofSeconds(15), "256m", "0.5", 64);
        service = new ProblemExecutionServiceImpl(properties, executor, imageRegistry);
        lenient().when(executor.execute(anyList())).thenReturn(SUCCESS);
        lenient().when(executor.execute(anyList(), any())).thenReturn(SUCCESS);
    }

    @Test
    @DisplayName("초안 보관은 초안 이미지 이름으로 저장소에 올린다")
    void storeDraft() {
        service.storeDraft("task-1");

        verify(imageRegistry).push("draft-task-1");
    }

    @Test
    @DisplayName("확정은 초안 이미지를 문제 이미지로 승격한다")
    void publishDraft() {
        service.publishDraft("task-1", 7L);

        verify(imageRegistry).promote("draft-task-1", "problem-7");
    }

    @Test
    @DisplayName("초안을 버리면 로컬 이미지와 저장소의 초안 이미지를 지운다")
    void discardDraft() {
        service.discardDraft("task-1");

        verify(executor).execute(List.of("docker", "rmi", "-f", "draft-task-1"));
        verify(imageRegistry).delete("draft-task-1");
    }

    @Test
    @DisplayName("문제를 지우면 로컬 이미지와 저장소의 문제 이미지를 지운다")
    void discard() {
        service.discard(7L);

        verify(executor).execute(List.of("docker", "rmi", "-f", "problem-7"));
        verify(imageRegistry).delete("problem-7");
    }

    @Test
    @DisplayName("로컬에 문제 이미지가 없으면 저장소에서 가져온 뒤 세션을 시작한다")
    void start_PullsMissingImage() {
        when(executor.execute(INSPECT)).thenReturn(FAILURE);

        service.start(1L, 7L);

        InOrder order = inOrder(executor, imageRegistry);
        order.verify(executor).execute(INSPECT);
        order.verify(imageRegistry).pull("problem-7");
        order.verify(executor).execute(argThat(
                command -> command.contains("run") && command.contains("session-1") && command.contains("problem-7")));
    }

    @Test
    @DisplayName("로컬에 문제 이미지가 있으면 저장소에서 가져오지 않는다")
    void start_UsesLocalImage() {
        service.start(1L, 7L);

        verify(imageRegistry, never()).pull(any());
    }

    @Test
    @DisplayName("채점은 새 컨테이너를 만들지 않고 풀이 세션에서 검증 스크립트를 실행한다")
    void judge_UsesSession() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(sessionOf("7"));
        when(executor.execute(VERIFY_IN_SESSION, "verify")).thenReturn(CORRECT);

        ExecutionResponse result = service.judge(1L, 7L, "verify");

        assertTrue(result.isCorrect());
        verify(executor, never()).execute(argThat(command -> command.contains("run") || command.contains("rm")));
    }

    @Test
    @DisplayName("오답이어도 세션을 유지한다")
    void judge_WrongKeepsSession() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(sessionOf("7"));
        when(executor.execute(VERIFY_IN_SESSION, "verify")).thenReturn(FAILURE);

        ExecutionResponse result = service.judge(1L, 7L, "verify");

        assertFalse(result.isCorrect());
        verify(executor, never()).execute(argThat(command -> command.contains("rm")));
    }

    @Test
    @DisplayName("세션이 없거나 다른 문제의 세션이면 채점하지 않는다")
    void judge_RequiresSession() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(FAILURE, sessionOf("8"));

        assertSessionNotFound();
        assertSessionNotFound();

        verify(executor, never()).execute(anyList(), any());
    }

    @Test
    @DisplayName("채점 중 세션이 만료되면 오답으로 처리하지 않는다")
    void judge_SessionExpiredWhileJudging() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(sessionOf("7"), FAILURE);
        when(executor.execute(VERIFY_IN_SESSION, "verify")).thenReturn(FAILURE);

        assertSessionNotFound();
    }

    @Test
    @DisplayName("입력한 명령어 원문이 있으면 명령어 기록에 남기고 실행한다")
    void run_RecordsTypedCommand() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(sessionOf("7"));

        service.run(1L, 7L, "cd /tmp\nls", " ls ");

        verify(executor).execute(argThat(command -> command.contains("exec")
                && command.stream().anyMatch(argument -> argument.contains(".bash_history"))
                && command.subList(command.size() - 2, command.size()).equals(List.of("cd /tmp\nls", "ls"))));
    }

    @Test
    @DisplayName("입력한 명령어 원문이 너무 길면 앞부분만 기록한다")
    void run_TruncatesLongTypedCommand() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(sessionOf("7"));

        service.run(1L, 7L, "ls", "a".repeat(5_000));

        verify(executor).execute(argThat(command -> command.get(command.size() - 1).length() == 2_000));
    }

    @Test
    @DisplayName("입력한 명령어 원문이 없으면 기록하지 않고 실행한다")
    void run_WithoutTypedCommand() {
        when(executor.execute(INSPECT_SESSION)).thenReturn(sessionOf("7"));

        service.run(1L, 7L, "whoami", null);

        verify(executor).execute(List.of(
                "docker", "exec", "session-1", "timeout", "-k", "1", "10", "bash", "-c", "whoami"));
    }

    @Test
    @DisplayName("명령어 기록을 읽지 못하거나 비어 있으면 null을 돌려준다")
    void findCommandHistory() {
        when(executor.execute(argThat(command -> command != null && command.contains("exec"))))
                .thenReturn(new ExecutionResponse(0, "ls\ntouch a.txt\n", ""), FAILURE, SUCCESS);

        assertEquals("ls\ntouch a.txt", service.findCommandHistory(1L));
        assertNull(service.findCommandHistory(1L));
        assertNull(service.findCommandHistory(1L));
    }

    private void assertSessionNotFound() {
        ProblemException exception = assertThrows(ProblemException.class, () -> service.judge(1L, 7L, "verify"));
        assertEquals(ProblemErrorCode.PROBLEM_SESSION_NOT_FOUND, exception.getErrorCode());
    }

    private ExecutionResponse sessionOf(final String problemId) {
        return new ExecutionResponse(0, problemId + "\n", "");
    }
}
