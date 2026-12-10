package com.example.leviathan.external.docker;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.external.docker.config.DockerProperties;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class DockerCommandExecutor {

    public static final int TIMEOUT_EXIT_CODE = 124;
    private static final String TIMEOUT_MESSAGE = "실행 시간이 초과되었습니다.\n";

    private final DockerProperties properties;

    public ExecutionResponse execute(final List<String> command) {
        return execute(command, "");
    }

    public ExecutionResponse execute(final List<String> command, final String input) {
        return execute(command, input, properties.processTimeout());
    }

    public ExecutionResponse execute(final List<String> command, final String input, final Duration timeout) {
        try {
            Process process = new ProcessBuilder(command).start();
            write(process.getOutputStream(), input);

            CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> read(process.getInputStream()));
            CompletableFuture<String> errorOutput = CompletableFuture.supplyAsync(() -> read(process.getErrorStream()));

            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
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
