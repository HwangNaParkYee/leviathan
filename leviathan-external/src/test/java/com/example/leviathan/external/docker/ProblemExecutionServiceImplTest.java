package com.example.leviathan.external.docker;

import com.example.leviathan._common.service.response.ExecutionResponse;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
        order.verify(executor).execute(org.mockito.ArgumentMatchers.argThat(
                command -> command.contains("run") && command.contains("session-1") && command.contains("problem-7")));
    }

    @Test
    @DisplayName("로컬에 문제 이미지가 있으면 저장소에서 가져오지 않는다")
    void start_UsesLocalImage() {
        service.start(1L, 7L);

        verify(imageRegistry, never()).pull(any());
    }

    @Test
    @DisplayName("채점 전에도 로컬에 문제 이미지가 없으면 저장소에서 가져온다")
    void judge_PullsMissingImage() {
        when(executor.execute(INSPECT)).thenReturn(FAILURE);

        service.judge(7L, "touch a.txt", "exit 3");

        verify(imageRegistry).pull("problem-7");
    }
}
