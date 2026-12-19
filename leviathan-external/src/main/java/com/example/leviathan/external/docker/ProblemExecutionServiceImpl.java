package com.example.leviathan.external.docker;

import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan.external.docker.config.DockerProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProblemExecutionServiceImpl implements ProblemExecutionService {

    private static final String PROBLEM_LABEL = "problem-id";
    private static final String DRAFT_IMAGE_PREFIX = "draft-";
    private static final String DOCKERFILE = "Dockerfile";
    private static final int COMMAND_HISTORY_MAX_BYTES = 20_000;
    private static final int TYPED_COMMAND_MAX_LENGTH = 2_000;
    private static final String RECORD_AND_RUN =
            "{ printf '%s\\n' \"$2\" >> ~/.bash_history; } 2>/dev/null; exec bash -c \"$1\"";
    private static final String READ_COMMAND_HISTORY =
            "[ -f ~/.bash_history ] || exit 0; tail -c " + COMMAND_HISTORY_MAX_BYTES + " ~/.bash_history";

    private final DockerProperties properties;
    private final DockerCommandExecutor executor;
    private final ProblemImageRegistry imageRegistry;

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
    public void storeDraft(final String taskId) {
        imageRegistry.push(draftImageName(taskId));
    }

    @Override
    public void publishDraft(final String taskId, final Long problemId) {
        imageRegistry.promote(draftImageName(taskId), imageName(problemId));
    }

    @Override
    public void discardDraft(final String taskId) {
        String imageName = draftImageName(taskId);
        executor.execute(List.of("docker", "rmi", "-f", imageName));
        FileSystemUtils.deleteRecursively(buildDir(imageName).toFile());
        imageRegistry.delete(imageName);
    }

    @Override
    public List<String> findDraftIds() {
        ExecutionResponse result = executor.execute(List.of(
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
        ensureImage(problemId);
        startContainer(sessionName(memberId), imageName(problemId), String.valueOf(problemId), properties.sessionLifetime());
    }

    @Override
    public ExecutionResponse run(final Long memberId, final Long problemId, final String command, final String typedCommand) {
        requireSession(memberId, problemId);

        List<String> dockerCommand = dockerExec(sessionName(memberId));
        dockerCommand.add("bash");
        dockerCommand.add("-c");
        if (typedCommand == null || typedCommand.isBlank()) {
            dockerCommand.add(command);
        } else {
            dockerCommand.addAll(List.of(RECORD_AND_RUN, "bash", command, truncate(typedCommand.strip())));
        }

        return executor.execute(dockerCommand);
    }

    @Override
    public String findCommandHistory(final Long memberId) {
        List<String> dockerCommand = dockerExec(sessionName(memberId));
        dockerCommand.addAll(List.of("bash", "-c", READ_COMMAND_HISTORY));

        ExecutionResponse result = executor.execute(dockerCommand);
        if (!result.isSuccess()) {
            log.warn("명령어 기록을 읽지 못했습니다. memberId={}, exitCode={}", memberId, result.exitCode());
            return null;
        }
        return result.output().isBlank() ? null : result.output().strip();
    }

    @Override
    public ExecutionResponse judge(final Long memberId, final Long problemId, final String verifyScript) {
        requireSession(memberId, problemId);

        ExecutionResponse result = executeScript(sessionName(memberId), verifyScript);
        if (!result.isCorrect()) {
            requireSession(memberId, problemId);
        }
        return result;
    }

    @Override
    public void stop(final Long memberId) {
        remove(sessionName(memberId));
    }

    @Override
    public void discard(final Long problemId) {
        executor.execute(List.of("docker", "rmi", "-f", imageName(problemId)));
        imageRegistry.delete(imageName(problemId));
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
            if (answerResult.exitCode() == DockerCommandExecutor.TIMEOUT_EXIT_CODE) {
                return answerResult;
            }

            return executeScript(judgeName, verifyScript);
        } finally {
            remove(judgeName);
        }
    }

    private void startContainer(final String containerName, final String imageName, final String label, final Duration lifetime) {
        ExecutionResponse result = executor.execute(List.of(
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

    private void ensureImage(final Long problemId) {
        String imageName = imageName(problemId);
        if (!executor.execute(List.of("docker", "image", "inspect", imageName)).isSuccess()) {
            imageRegistry.pull(imageName);
        }
    }

    private ExecutionResponse executeScript(final String containerName, final String script) {
        List<String> dockerCommand = dockerExec(containerName, "-i");
        dockerCommand.add("bash");
        dockerCommand.add("-s");

        return executor.execute(dockerCommand, script);
    }

    private void remove(final String containerName) {
        executor.execute(List.of("docker", "rm", "-f", containerName));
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

    private String truncate(final String typedCommand) {
        if (typedCommand.length() <= TYPED_COMMAND_MAX_LENGTH) {
            return typedCommand;
        }
        return typedCommand.substring(0, TYPED_COMMAND_MAX_LENGTH);
    }

    private void requireSession(final Long memberId, final Long problemId) {
        ExecutionResponse result = executor.execute(List.of(
                "docker", "container", "inspect",
                "--format", "{{index .Config.Labels \"" + PROBLEM_LABEL + "\"}}",
                sessionName(memberId)
        ));

        if (!result.isSuccess() || !result.output().strip().equals(String.valueOf(problemId))) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_SESSION_NOT_FOUND);
        }
    }
}
