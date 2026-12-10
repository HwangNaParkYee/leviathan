package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.enums.ProblemFile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProblemEnvironmentService {

    private static final String DRAFT_DIRECTORY = "drafts/";
    private static final String DRAFT_PATH_FORMAT = DRAFT_DIRECTORY + "%s/";

    private final ProblemVerificationService problemVerificationService;
    private final ProblemFileStorage problemFileStorage;

    public void saveDraft(final String taskId, final GeneratedProblemResponse generated) {
        String draftPath = draftPath(taskId);

        problemFileStorage.save(draftPath, ProblemFile.DOCKERFILE.getFileName(), generated.getDockerfile());
        problemFileStorage.save(draftPath, ProblemFile.VERIFY_SCRIPT.getFileName(), generated.getVerifyScript());
        problemFileStorage.save(draftPath, ProblemFile.SOLUTION_SCRIPT.getFileName(), generated.getSolutionScript());
    }

    public void publishDraft(final String taskId, final Problem problem) {
        String draftPath = draftPath(taskId);
        problem.registerEnvironment();

        for (ProblemFile file : ProblemFile.values()) {
            String content = problemFileStorage.read(draftPath, file.getFileName());
            problemFileStorage.save(problem.getStoragePath(), file.getFileName(), content);
        }
    }

    public void discardDraft(final String taskId) {
        problemFileStorage.deleteDirectory(draftPath(taskId));
    }

    public List<String> findDraftIds() {
        return problemFileStorage.listDirectories(DRAFT_DIRECTORY);
    }

    public String getVerifyScript(final Problem problem) {
        if (!problem.hasStoredEnvironment()) {
            return problemVerificationService.getScript(problem);
        }
        return problemFileStorage.read(problem.getStoragePath(), ProblemFile.VERIFY_SCRIPT.getFileName());
    }

    public void discard(final Problem problem) {
        if (problem.hasStoredEnvironment()) {
            problemFileStorage.deleteDirectory(problem.getStoragePath());
        }
    }

    private String draftPath(final String taskId) {
        return DRAFT_PATH_FORMAT.formatted(taskId);
    }
}
