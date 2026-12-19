package com.example.leviathan.external.aws.ecr;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.external.aws.ecr.config.AwsEcrProperties;
import com.example.leviathan.external.docker.DockerCommandExecutor;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.ecr.EcrClient;
import software.amazon.awssdk.services.ecr.model.AuthorizationData;
import software.amazon.awssdk.services.ecr.model.BatchDeleteImageRequest;
import software.amazon.awssdk.services.ecr.model.BatchGetImageRequest;
import software.amazon.awssdk.services.ecr.model.BatchGetImageResponse;
import software.amazon.awssdk.services.ecr.model.EcrException;
import software.amazon.awssdk.services.ecr.model.GetAuthorizationTokenResponse;
import software.amazon.awssdk.services.ecr.model.Image;
import software.amazon.awssdk.services.ecr.model.ImageAlreadyExistsException;
import software.amazon.awssdk.services.ecr.model.PutImageRequest;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EcrProblemImageRegistryTest {

    private static final String HOST = "123456789012.dkr.ecr.ap-northeast-2.amazonaws.com";
    private static final String REPOSITORY = "leviathan-problems-test";
    private static final String REMOTE_DRAFT = HOST + "/" + REPOSITORY + ":draft-task-1";
    private static final String REMOTE_PROBLEM = HOST + "/" + REPOSITORY + ":problem-7";
    private static final Duration TRANSFER_TIMEOUT = Duration.ofMinutes(5);
    private static final ExecutionResponse SUCCESS = new ExecutionResponse(0, "", "");
    private static final ExecutionResponse FAILURE = new ExecutionResponse(1, "", "denied");

    @Mock
    private EcrClient ecrClient;

    @Mock
    private DockerCommandExecutor executor;

    private EcrProblemImageRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new EcrProblemImageRegistry(
                ecrClient, new AwsEcrProperties("ap-northeast-2", REPOSITORY, TRANSFER_TIMEOUT, Duration.ofSeconds(10), Duration.ofSeconds(3)), executor);
        lenient().when(executor.execute(anyList())).thenReturn(SUCCESS);
        lenient().when(executor.execute(anyList(), any())).thenReturn(SUCCESS);
        lenient().when(executor.execute(anyList(), any(), any())).thenReturn(SUCCESS);
    }

    @Test
    @DisplayName("보관하면 로그인한 뒤 저장소 주소로 태그를 붙여 올리고 로컬의 저장소 주소 태그는 지운다")
    void push() {
        stubAuthorization(Instant.now().plus(Duration.ofHours(12)));

        registry.push("draft-task-1");

        InOrder order = inOrder(executor);
        order.verify(executor).execute(List.of("docker", "login", "--username", "AWS", "--password-stdin", HOST), "token-value");
        order.verify(executor).execute(List.of("docker", "tag", "draft-task-1", REMOTE_DRAFT));
        order.verify(executor).execute(List.of("docker", "push", REMOTE_DRAFT), "", TRANSFER_TIMEOUT);
        order.verify(executor).execute(List.of("docker", "rmi", REMOTE_DRAFT));
    }

    @Test
    @DisplayName("올리기에 실패하면 PROBLEM_IMAGE_STORE_FAILED를 던지고 로컬의 저장소 주소 태그는 지운다")
    void push_Fails() {
        stubAuthorization(Instant.now().plus(Duration.ofHours(12)));
        when(executor.execute(List.of("docker", "push", REMOTE_DRAFT), "", TRANSFER_TIMEOUT)).thenReturn(FAILURE);

        ProblemException e = assertThrows(ProblemException.class, () -> registry.push("draft-task-1"));

        assertEquals(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED, e.getErrorCode());
        verify(executor).execute(List.of("docker", "rmi", REMOTE_DRAFT));
    }

    @Test
    @DisplayName("로그인이 유효한 동안에는 다시 로그인하지 않는다")
    void login_Reused() {
        stubAuthorization(Instant.now().plus(Duration.ofHours(12)));

        registry.push("draft-task-1");
        registry.push("draft-task-1");

        verify(ecrClient, times(1)).getAuthorizationToken();
    }

    @Test
    @DisplayName("로그인 만료가 가까우면 다시 로그인한다")
    void login_Refreshed() {
        stubAuthorization(Instant.now().plus(Duration.ofMinutes(10)));

        registry.push("draft-task-1");
        registry.push("draft-task-1");

        verify(ecrClient, times(2)).getAuthorizationToken();
    }

    @Test
    @DisplayName("가져오면 저장소에서 받아 로컬 이름으로 태그를 붙인다")
    void pull() {
        stubAuthorization(Instant.now().plus(Duration.ofHours(12)));

        registry.pull("problem-7");

        InOrder order = inOrder(executor);
        order.verify(executor).execute(List.of("docker", "pull", REMOTE_PROBLEM), "", TRANSFER_TIMEOUT);
        order.verify(executor).execute(List.of("docker", "tag", REMOTE_PROBLEM, "problem-7"));
        order.verify(executor).execute(List.of("docker", "rmi", REMOTE_PROBLEM));
    }

    @Test
    @DisplayName("가져오기에 실패하면 PROBLEM_IMAGE_FETCH_FAILED")
    void pull_Fails() {
        stubAuthorization(Instant.now().plus(Duration.ofHours(12)));
        when(executor.execute(List.of("docker", "pull", REMOTE_PROBLEM), "", TRANSFER_TIMEOUT)).thenReturn(FAILURE);

        ProblemException e = assertThrows(ProblemException.class, () -> registry.pull("problem-7"));

        assertEquals(ProblemErrorCode.PROBLEM_IMAGE_FETCH_FAILED, e.getErrorCode());
        verify(executor, never()).execute(List.of("docker", "tag", REMOTE_PROBLEM, "problem-7"));
    }

    @Test
    @DisplayName("확정하면 초안 이미지의 매니페스트에 문제 태그를 추가한다")
    void promote() {
        stubDraftImage();

        registry.promote("draft-task-1", "problem-7");

        PutImageRequest request = capturePutImage();
        assertEquals(REPOSITORY, request.repositoryName());
        assertEquals("manifest", request.imageManifest());
        assertEquals("application/vnd.docker.distribution.manifest.v2+json", request.imageManifestMediaType());
        assertEquals("problem-7", request.imageTag());
        verify(executor).execute(List.of("docker", "tag", "draft-task-1", "problem-7"));
    }

    @Test
    @DisplayName("저장소에 초안 이미지가 없으면 PROBLEM_IMAGE_STORE_FAILED")
    void promote_DraftMissing() {
        when(ecrClient.batchGetImage(anyConsumer())).thenReturn(BatchGetImageResponse.builder().build());

        ProblemException e = assertThrows(ProblemException.class, () -> registry.promote("draft-task-1", "problem-7"));

        assertEquals(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED, e.getErrorCode());
        verify(ecrClient, never()).putImage(anyConsumer());
    }

    @Test
    @DisplayName("이미 같은 태그가 붙어 있으면 성공으로 본다")
    void promote_AlreadyTagged() {
        stubDraftImage();
        when(ecrClient.putImage(anyConsumer())).thenThrow(ImageAlreadyExistsException.builder().build());

        assertDoesNotThrow(() -> registry.promote("draft-task-1", "problem-7"));
    }

    @Test
    @DisplayName("삭제는 해당 태그만 지우고 실패해도 예외를 던지지 않는다")
    void delete() {
        when(ecrClient.batchDeleteImage(anyConsumer())).thenThrow(EcrException.builder().message("unavailable").build());

        assertDoesNotThrow(() -> registry.delete("draft-task-1"));

        ArgumentCaptor<Consumer<BatchDeleteImageRequest.Builder>> captor = ArgumentCaptor.captor();
        verify(ecrClient).batchDeleteImage(captor.capture());
        BatchDeleteImageRequest.Builder builder = BatchDeleteImageRequest.builder();
        captor.getValue().accept(builder);
        assertEquals("draft-task-1", builder.build().imageIds().get(0).imageTag());
        assertEquals(REPOSITORY, builder.build().repositoryName());
    }

    private void stubAuthorization(final Instant expiresAt) {
        String token = Base64.getEncoder().encodeToString("AWS:token-value".getBytes(StandardCharsets.UTF_8));
        when(ecrClient.getAuthorizationToken()).thenReturn(GetAuthorizationTokenResponse.builder()
                .authorizationData(AuthorizationData.builder()
                        .authorizationToken(token)
                        .proxyEndpoint("https://" + HOST)
                        .expiresAt(expiresAt)
                        .build())
                .build());
    }

    private void stubDraftImage() {
        when(ecrClient.batchGetImage(anyConsumer())).thenAnswer(invocation -> {
            Consumer<BatchGetImageRequest.Builder> consumer = invocation.getArgument(0);
            BatchGetImageRequest.Builder builder = BatchGetImageRequest.builder();
            consumer.accept(builder);
            assertEquals("draft-task-1", builder.build().imageIds().get(0).imageTag());
            return BatchGetImageResponse.builder()
                    .images(Image.builder()
                            .imageManifest("manifest")
                            .imageManifestMediaType("application/vnd.docker.distribution.manifest.v2+json")
                            .build())
                    .build();
        });
    }

    private PutImageRequest capturePutImage() {
        ArgumentCaptor<Consumer<PutImageRequest.Builder>> captor = ArgumentCaptor.captor();
        verify(ecrClient).putImage(captor.capture());
        PutImageRequest.Builder builder = PutImageRequest.builder();
        captor.getValue().accept(builder);
        return builder.build();
    }

    private static <T> Consumer<T> anyConsumer() {
        return any();
    }
}
