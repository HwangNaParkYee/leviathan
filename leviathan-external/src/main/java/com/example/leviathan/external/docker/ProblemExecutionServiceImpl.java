package com.example.leviathan.external.docker;

import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan._common.service.ProblemExecutionService;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
public class ProblemExecutionServiceImpl implements ProblemExecutionService {

    private static final String PROBLEM_LABEL = "problem-id";
    private static final long SESSION_SECONDS = 1800;
    private static final long EXEC_TIMEOUT_SECONDS = 10;
    private static final long PROCESS_TIMEOUT_SECONDS = 15;
    private static final int TIMEOUT_EXIT_CODE = 124;
    private static final String TIMEOUT_MESSAGE = "실행 시간이 초과되었습니다.\n";

    @Override
    public void prepare(final Long problemId, final String dockerfile) {
        String basePath = System.getProperty("user.dir") + "/docker_problems_file";
        String problemDirPath = basePath + "/" + imageName(problemId);

        File problemDir = new File(problemDirPath);
        if (!problemDir.exists()) {
            boolean created = problemDir.mkdirs();
            if (!created) {
                throw new RuntimeException("문제 디렉토리 생성 실패: " + problemDirPath);
            }
        }

        try {
            File dockerFile = new File(problemDir, "Dockerfile");
            java.nio.file.Files.writeString(dockerFile.toPath(), dockerfile);
        } catch (Exception e) {
            throw new RuntimeException("파일 생성 중 오류 발생", e);
        }

        try {
            ProcessBuilder builder = new ProcessBuilder(
                    "docker", "build", "-t", imageName(problemId), "."
            );

            builder.directory(problemDir);
            builder.inheritIO();

            Process process = builder.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                throw new RuntimeException("Docker 이미지 빌드 실패. 종료 코드: " + exitCode);
            }
        } catch (Exception e) {
            throw new RuntimeException("Docker 빌드 중 오류 발생", e);
        }
    }

    @Override
    public void start(final Long memberId, final Long problemId) {
        stop(memberId);

        ExecutionResponse result = execute(List.of(
                "docker", "run", "-d", "--rm", "--init",
                "--name", sessionName(memberId),
                "--label", PROBLEM_LABEL + "=" + problemId,
                "--memory", "256m",
                "--cpus", "0.5",
                "--pids-limit", "64",
                "--security-opt", "no-new-privileges",
                imageName(problemId),
                "sleep", String.valueOf(SESSION_SECONDS)
        ));

        if (!result.isSuccess()) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED);
        }
    }

    @Override
    public ExecutionResponse run(final Long memberId, final Long problemId, final String command) {
        requireSession(memberId, problemId);

        List<String> dockerCommand = dockerExec(memberId);
        dockerCommand.add("bash");
        dockerCommand.add("-c");
        dockerCommand.add(command);

        return execute(dockerCommand);
    }

    @Override
    public ExecutionResponse judge(final Long memberId, final Long problemId, final String verifyScript) {
        requireSession(memberId, problemId);

        List<String> dockerCommand = dockerExec(memberId, "-i");
        dockerCommand.add("bash");
        dockerCommand.add("-s");

        return execute(dockerCommand, verifyScript);
    }

    @Override
    public void stop(final Long memberId) {
        execute(List.of("docker", "rm", "-f", sessionName(memberId)));
    }

    private String imageName(final Long problemId) {
        return "problem-" + problemId;
    }

    private String sessionName(final Long memberId) {
        return "session-" + memberId;
    }

    private List<String> dockerExec(final Long memberId, final String... options) {
        List<String> command = new ArrayList<>(List.of("docker", "exec"));
        command.addAll(List.of(options));
        command.addAll(List.of(
                sessionName(memberId),
                "timeout", "-k", "1", String.valueOf(EXEC_TIMEOUT_SECONDS)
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

            if (!process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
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
