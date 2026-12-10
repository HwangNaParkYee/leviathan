package com.example.leviathan.external.storage;

import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@ConditionalOnProperty(prefix = "aws.s3", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LocalProblemFileStorage implements ProblemFileStorage {

    private final Path root;

    public LocalProblemFileStorage(@Value("${problem.storage.local-path:${user.dir}/problem_storage}") final String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public void save(final String directory, final String fileName, final String content) {
        try {
            Path target = resolve(directory).resolve(fileName);
            Files.createDirectories(target.getParent());
            Files.writeString(target, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }

    @Override
    public String read(final String directory, final String fileName) {
        try {
            return Files.readString(resolve(directory).resolve(fileName), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }

    @Override
    public void deleteDirectory(final String directory) {
        try {
            FileSystemUtils.deleteRecursively(resolve(directory));
        } catch (IOException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }

    private Path resolve(final String directory) {
        Path resolved = root.resolve(directory).normalize();
        if (!resolved.startsWith(root)) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED);
        }
        return resolved;
    }
}
