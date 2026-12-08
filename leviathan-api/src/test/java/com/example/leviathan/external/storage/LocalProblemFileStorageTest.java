package com.example.leviathan.external.storage;

import com.example.leviathan.problem.exception.ProblemException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalProblemFileStorageTest {

    private static final String DIRECTORY = "problems/12/v1/";

    @TempDir
    private Path root;

    @Test
    @DisplayName("저장한 파일을 같은 경로에서 다시 읽는다")
    void saveAndRead() {
        LocalProblemFileStorage storage = new LocalProblemFileStorage(root.toString());

        storage.save(DIRECTORY, "verify.sh", "exit 3\n");

        assertEquals("exit 3\n", storage.read(DIRECTORY, "verify.sh"));
        assertTrue(Files.exists(root.resolve("problems/12/v1/verify.sh")));
    }

    @Test
    @DisplayName("디렉터리를 지우면 그 안의 파일을 읽을 수 없다")
    void deleteDirectory() {
        LocalProblemFileStorage storage = new LocalProblemFileStorage(root.toString());
        storage.save(DIRECTORY, "Dockerfile", "FROM ubuntu");

        storage.deleteDirectory(DIRECTORY);

        assertThrows(ProblemException.class, () -> storage.read(DIRECTORY, "Dockerfile"));
        storage.deleteDirectory(DIRECTORY);
    }

    @Test
    @DisplayName("저장소 밖을 가리키는 경로는 거부한다")
    void rejectsPathOutsideRoot() {
        LocalProblemFileStorage storage = new LocalProblemFileStorage(root.toString());

        assertThrows(ProblemException.class, () -> storage.save("../outside/", "a.txt", "x"));
    }
}
