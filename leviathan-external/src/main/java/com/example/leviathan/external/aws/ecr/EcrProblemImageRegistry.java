package com.example.leviathan.external.aws.ecr;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.external.aws.ecr.config.AwsEcrProperties;
import com.example.leviathan.external.docker.DockerCommandExecutor;
import com.example.leviathan.external.docker.ProblemImageRegistry;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.ecr.EcrClient;
import software.amazon.awssdk.services.ecr.model.AuthorizationData;
import software.amazon.awssdk.services.ecr.model.Image;
import software.amazon.awssdk.services.ecr.model.ImageAlreadyExistsException;
import software.amazon.awssdk.services.ecr.model.ImageIdentifier;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EcrProblemImageRegistry implements ProblemImageRegistry {

    private static final String USERNAME = "AWS";
    private static final String CREDENTIAL_DELIMITER = ":";
    private static final Duration LOGIN_REFRESH_MARGIN = Duration.ofMinutes(30);

    private final EcrClient ecrClient;
    private final AwsEcrProperties properties;
    private final DockerCommandExecutor executor;

    private String registryHost;
    private Instant loginExpiresAt = Instant.EPOCH;

    @Override
    public void push(final String imageName) {
        try {
            String remoteImageName = remoteImageName(imageName, ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED);
            require(executor.execute(List.of("docker", "tag", imageName, remoteImageName)), ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED);
            try {
                require(transfer(List.of("docker", "push", remoteImageName)), ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED);
            } finally {
                executor.execute(List.of("docker", "rmi", remoteImageName));
            }
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED, e);
        }
    }

    @Override
    public void pull(final String imageName) {
        try {
            String remoteImageName = remoteImageName(imageName, ProblemErrorCode.PROBLEM_IMAGE_FETCH_FAILED);
            require(transfer(List.of("docker", "pull", remoteImageName)), ProblemErrorCode.PROBLEM_IMAGE_FETCH_FAILED);
            try {
                require(executor.execute(List.of("docker", "tag", remoteImageName, imageName)), ProblemErrorCode.PROBLEM_IMAGE_FETCH_FAILED);
            } finally {
                executor.execute(List.of("docker", "rmi", remoteImageName));
            }
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_FETCH_FAILED, e);
        }
    }

    @Override
    public void promote(final String draftImageName, final String imageName) {
        try {
            Image draft = ecrClient.batchGetImage(request -> request
                            .repositoryName(properties.repository())
                            .imageIds(tagOf(draftImageName)))
                    .images().stream()
                    .findFirst()
                    .orElseThrow(() -> new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED));

            ecrClient.putImage(request -> request
                    .repositoryName(properties.repository())
                    .imageManifest(draft.imageManifest())
                    .imageManifestMediaType(draft.imageManifestMediaType())
                    .imageTag(imageName));
        } catch (ImageAlreadyExistsException e) {
            log.info("이미 등록된 문제 이미지입니다. imageName={}", imageName);
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED, e);
        }
        executor.execute(List.of("docker", "tag", draftImageName, imageName));
    }

    @Override
    public void delete(final String imageName) {
        try {
            ecrClient.batchDeleteImage(request -> request
                    .repositoryName(properties.repository())
                    .imageIds(tagOf(imageName)));
        } catch (SdkException e) {
            log.warn("문제 이미지 삭제에 실패했습니다. imageName={}", imageName, e);
        }
    }

    private ExecutionResponse transfer(final List<String> command) {
        return executor.execute(command, "", properties.transferTimeout());
    }

    private void require(final ExecutionResponse result, final ProblemErrorCode errorCode) {
        if (!result.isSuccess()) {
            log.warn("문제 이미지 명령이 실패했습니다. error={}", result.errorOutput());
            throw new ProblemException(errorCode);
        }
    }

    private String remoteImageName(final String imageName, final ProblemErrorCode errorCode) {
        return login(errorCode) + "/" + properties.repository() + ":" + imageName;
    }

    private synchronized String login(final ProblemErrorCode errorCode) {
        if (Instant.now().isBefore(loginExpiresAt.minus(LOGIN_REFRESH_MARGIN))) {
            return registryHost;
        }

        AuthorizationData authorization = ecrClient.getAuthorizationToken().authorizationData().get(0);
        String host = URI.create(authorization.proxyEndpoint()).getHost();
        String credential = new String(Base64.getDecoder().decode(authorization.authorizationToken()), StandardCharsets.UTF_8);
        String password = credential.substring(credential.indexOf(CREDENTIAL_DELIMITER) + 1);

        ExecutionResponse result = executor.execute(
                List.of("docker", "login", "--username", USERNAME, "--password-stdin", host), password);
        require(result, errorCode);

        registryHost = host;
        loginExpiresAt = authorization.expiresAt();
        return registryHost;
    }

    private ImageIdentifier tagOf(final String imageName) {
        return ImageIdentifier.builder().imageTag(imageName).build();
    }
}
