package com.example.leviathan.external.docker;

import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan.external.docker.config.DockerProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class ProblemExecutionServiceImpl implements ProblemExecutionService {

    private static final String PROBLEM_LABEL = "problem-id";
    private static final String DRAFT_IMAGE_PREFIX = "draft-";
    private static final String DOCKERFILE = "Dockerfile";
    private static final int TIMEOUT_EXIT_CODE = 124;
    private static final String TIMEOUT_MESSAGE = "실행 시간이 초과되었습니다.\n";

    private final DockerProperties properties;

    @Override
    public void prepareDraft(final String taskId, final String dockerfile) {
        String imageName = draftImageName(taskId);
        Path buildDir = buildDir(imageName);

        writeDockerfile(buildDir, dockerfile);
        build(buildDir, imageName);
    }

    @Override
    public ExecutionResponse judgeDraft(final String taskId, final String answer, final String verifyScript) {
        return judgeImage(draftImageName(taskId), taskId, answer, verifyScript);
    }

    @Override
    public void publishDraft(final String taskId, final Long problemId) {
        ExecutionResponse result = execute(List.of("docker", "tag", draftImageName(taskId), imageName(problemId)));
        if (!result.isSuccess()) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED);
        }
    }

    @Override
    public void discardDraft(final String taskId) {
        String imageName = draftImageName(taskId);
        execute(List.of("docker", "rmi", "-f", imageName));
        FileSystemUtils.deleteRecursively(buildDir(imageName).toFile());
    }

    @Override
    public List<String> findDraftIds() {
        ExecutionResponse result = execute(List.of(
                "docker", "images", "--format", "{{.Repository}}", "--filter", "reference=" + DRAFT_IMAGE_PREFIX + "*"));
        if (!result.isSuccess()) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED);
        }
        return result.output().lines()
                .map(String::strip)
                .filter(repository -> repository.startsWith(DRAFT_IMAGE_PREFIX))
                .map(repository -> repository.substring(DRAFT_IMAGE_PREFIX.length()))
                .distinct()
                .toList();
    }

    @Override
    public void start(final Long memberId, final Long problemId) {
        stop(memberId);
        startContainer(sessionName(memberId), imageName(problemId), String.valueOf(problemId), properties.sessionLifetime());
    }

    @Override
    public ExecutionResponse run(final Long memberId, final Long problemId, final String command) {
        requireSession(memberId, problemId);

        List<String> dockerCommand = dockerExec(sessionName(memberId));
        dockerCommand.add("bash");
        dockerCommand.add("-c");
        dockerCommand.add(command);

        return execute(dockerCommand);
    }

    @Override
    public ExecutionResponse judge(final Long problemId, final String answer, final String verifyScript) {
        return judgeImage(imageName(problemId), String.valueOf(problemId), answer, verifyScript);
    }

    @Override
    public void stop(final Long memberId) {
        remove(sessionName(memberId));
    }

    @Override
    public void discard(final Long problemId) {
        execute(List.of("docker", "rmi", "-f", imageName(problemId)));
    }

    private void writeDockerfile(final Path buildDir, final String dockerfile) {
        try {
            Files.createDirectories(buildDir);
            Files.writeString(buildDir.resolve(DOCKERFILE), dockerfile);
        } catch (IOException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_BUILD_FAILED, e);
        }
    }

    private void build(final Path buildDir, final String imageName) {
        try {
            Process process = new ProcessBuilder("docker", "build", "-t", imageName, ".")
                    .directory(buildDir.toFile())
                    .inheritIO()
                    .start();

            if (process.waitFor() != 0) {
                throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_BUILD_FAILED);
            }
        } catch (IOException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_BUILD_FAILED, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_BUILD_FAILED, e);
        }
    }

    private ExecutionResponse judgeImage(final String imageName, final String label, final String answer, final String verifyScript) {
        String judgeName = judgeName();
        startContainer(judgeName, imageName, label, properties.judgeLifetime());

        try {
            ExecutionResponse answerResult = executeScript(judgeName, answer);
            if (answerResult.exitCode() == TIMEOUT_EXIT_CODE) {
                return answerResult;
            }

            return executeScript(judgeName, verifyScript);
        } finally {
            remove(judgeName);
        }
    }

    private void startContainer(final String containerName, final String imageName, final String label, final Duration lifetime) {
        ExecutionResponse result = execute(List.of(
                "docker", "run", "-d", "--rm", "--init",
                "--name", containerName,
                "--label", PROBLEM_LABEL + "=" + label,
                "--memory", properties.memory(),
                "--cpus", properties.cpus(),
                "--pids-limit", String.valueOf(properties.pidsLimit()),
                "--security-opt", "no-new-privileges",
                imageName,
                "sleep", String.valueOf(lifetime.toSeconds())
        ));

        if (!result.isSuccess()) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED);
        }
    }

    private ExecutionResponse executeScript(final String containerName, final String script) {
        List<String> dockerCommand = dockerExec(containerName, "-i");
        dockerCommand.add("bash");
        dockerCommand.add("-s");

        return execute(dockerCommand, script);
    }

    private void remove(final String containerName) {
        execute(List.of("docker", "rm", "-f", containerName));
    }

    private String imageName(final Long problemId) {
        return "problem-" + problemId;
    }

    private String draftImageName(final String taskId) {
        return DRAFT_IMAGE_PREFIX + taskId;
    }

    private Path buildDir(final String imageName) {
        return Path.of(properties.buildPath()).toAbsolutePath().resolve(imageName);
    }

    private String sessionName(final Long memberId) {
        return "session-" + memberId;
    }

    private String judgeName() {
        return "judge-" + UUID.randomUUID();
    }

    private List<String> dockerExec(final String containerName, final String... options) {
        List<String> command = new ArrayList<>(List.of("docker", "exec"));
        command.addAll(List.of(options));
        command.addAll(List.of(
                containerName,
                "timeout", "-k", "1", String.valueOf(properties.execTimeout().toSeconds())
        ));
        return command;
    }

    private void requireSession(final Long memberId, final Long problemId) {
        ExecutionResponse result = execute(List.of(
                "docker", "container", "inspect",
                "--format", "{{index .Config.Labels \"" + PROBLEM_LABEL + "\"}}",
                sessionName(memberId)
        ));

        if (!result.isSuccess() || !result.output().strip().equals(String.valueOf(problemId))) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_SESSION_NOT_FOUND);
        }
    }

    private ExecutionResponse execute(final List<String> command) {
        return execute(command, "");
    }

    private ExecutionResponse execute(final List<String> command, final String input) {
        try {
            Process process = new ProcessBuilder(command).start();
            write(process.getOutputStream(), input);

            CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> read(process.getInputStream()));
            CompletableFuture<String> errorOutput = CompletableFuture.supplyAsync(() -> read(process.getErrorStream()));

            if (!process.waitFor(properties.processTimeout().toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return new ExecutionResponse(TIMEOUT_EXIT_CODE, output.join(), errorOutput.join() + TIMEOUT_MESSAGE);
            }

            if (process.exitValue() == TIMEOUT_EXIT_CODE) {
                return new ExecutionResponse(TIMEOUT_EXIT_CODE, output.join(), errorOutput.join() + TIMEOUT_MESSAGE);
            }

            return new ExecutionResponse(process.exitValue(), output.join(), errorOutput.join());

        } catch (IOException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED, e);
        }
    }

    private void write(final OutputStream stream, final String input) throws IOException {
        try (stream) {
            stream.write(input.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            if (!input.isEmpty()) {
                throw e;
            }
        }
    }

    private String read(final InputStream stream) {
        try (stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
