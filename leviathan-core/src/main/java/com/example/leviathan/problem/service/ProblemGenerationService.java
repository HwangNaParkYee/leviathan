package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.ProblemGenerationStore;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.repository.ProblemRepository;
import com.example.leviathan.problem.domain.ProblemGeneration;
import com.example.leviathan.problem.event.ProblemGenerationRequestedEvent;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProblemGenerationService {

    private static final int MAX_PROMPT_LENGTH = 500;
    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 5;

    private final ProblemRepository problemRepository;
    private final ProblemGenerationStore generationStore;
    private final ProblemExecutionService problemExecutionService;
    private final ProblemEnvironmentService problemEnvironmentService;
    private final ProblemGenerationProperties properties;
    private final ApplicationEventPublisher eventPublisher;

    public ProblemGeneration request(final Member member, final String prompt, final int level) {
        validateRequest(prompt, level);
        releasePrevious(member.getId());

        ProblemGeneration generation = ProblemGeneration.create(UUID.randomUUID().toString(), member.getId(), prompt, level);
        if (!generationStore.occupy(member.getId(), generation.taskId(), properties.draftTtl())) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_IN_PROGRESS);
        }
        generationStore.save(generation, properties.draftTtl());
        eventPublisher.publishEvent(new ProblemGenerationRequestedEvent(generation.taskId(), prompt, level));
        return generation;
    }

    public ProblemGeneration get(final String taskId, final Member member) {
        ProblemGeneration generation = generationStore.find(taskId)
                .filter(found -> found.isRequestedBy(member.getId()) || member.isAdmin())
                .orElseThrow(() -> new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_NOT_FOUND));
        return expireIfTimedOut(generation);
    }

    public void complete(final String taskId, final GeneratedProblemResponse generated) {
        if (!isPending(taskId)) {
            return;
        }

        try {
            problemEnvironmentService.saveDraft(taskId, generated);
            problemExecutionService.prepareDraft(taskId, generated.getDockerfile());
            verifySolvable(taskId, generated);
            problemExecutionService.storeDraft(taskId);
        } catch (RuntimeException e) {
            discardDraft(taskId);
            throw e;
        }

        ProblemGeneration generation = generationStore.find(taskId).filter(ProblemGeneration::isPending).orElse(null);
        if (generation == null) {
            discardDraft(taskId);
            return;
        }
        generationStore.save(
                generation.ready(generated.getTitle(), generated.getQuestion(), generated.getHint()),
                properties.draftTtl());
    }

    @Transactional
    public Problem confirm(final String taskId, final Member member) {
        ProblemGeneration generation = getOwned(taskId, member);
        if (!generation.isReady() || !generationStore.lock(taskId, properties.confirmLockTtl())) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_NOT_READY);
        }

        Problem problem;
        try {
            problem = publish(generation, member);
        } catch (RuntimeException e) {
            generationStore.unlock(taskId);
            throw e;
        }

        registerAfterConfirmation(generation, problem);
        generationStore.save(generation.complete(problem.getId()), properties.draftTtl());
        return problem;
    }

    public void discard(final String taskId, final Member member) {
        ProblemGeneration generation = getOwned(taskId, member);
        generationStore.delete(taskId);
        generationStore.release(generation.memberId(), taskId);
        if (generation.isReady()) {
            discardDraft(taskId);
        }
    }

    public void fail(final String taskId, final ProblemGenerationFailureType failureType) {
        generationStore.find(taskId)
                .filter(ProblemGeneration::isPending)
                .ifPresent(generation -> fail(generation, failureType));
    }

    public void discardAbandonedDrafts() {
        List<String> draftIds = Stream
                .concat(problemExecutionService.findDraftIds().stream(), problemEnvironmentService.findDraftIds().stream())
                .distinct()
                .toList();

        for (String taskId : draftIds) {
            boolean abandoned = generationStore.find(taskId)
                    .map(generation -> !generation.holdsDraft())
                    .orElse(true);
            if (abandoned) {
                discardDraft(taskId);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Problem> findGeneratedBy(final Member member) {
        return problemRepository.findAllByMember(member);
    }

    private Problem publish(final ProblemGeneration generation, final Member member) {
        Problem problem = problemRepository.save(Problem.create(
                member, generation.title(), generation.question(), generation.hint(), generation.level()));
        try {
            problemEnvironmentService.publishDraft(generation.taskId(), problem);
            problemExecutionService.publishDraft(generation.taskId(), problem.getId());
        } catch (RuntimeException e) {
            discardPublished(problem);
            throw e;
        }
        return problem;
    }

    private ProblemGeneration getOwned(final String taskId, final Member member) {
        return generationStore.find(taskId)
                .filter(found -> found.isRequestedBy(member.getId()))
                .orElseThrow(() -> new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_NOT_FOUND));
    }

    private boolean isPending(final String taskId) {
        return generationStore.find(taskId).filter(ProblemGeneration::isPending).isPresent();
    }

    private void releasePrevious(final Long memberId) {
        ProblemGeneration previous = generationStore.findTaskIdOf(memberId)
                .flatMap(generationStore::find)
                .map(this::expireIfTimedOut)
                .orElse(null);
        if (previous == null) {
            return;
        }
        if (previous.isPending()) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_IN_PROGRESS);
        }
        if (previous.isReady()) {
            generationStore.delete(previous.taskId());
            discardDraft(previous.taskId());
        }
        generationStore.release(memberId, previous.taskId());
    }

    private ProblemGeneration expireIfTimedOut(final ProblemGeneration generation) {
        if (generation.isExpired(properties.timeout(), Instant.now())) {
            return fail(generation, ProblemGenerationFailureType.TIMEOUT);
        }
        return generation;
    }

    private ProblemGeneration fail(final ProblemGeneration generation, final ProblemGenerationFailureType failureType) {
        ProblemGeneration failed = generation.fail(failureType);
        generationStore.save(failed, properties.draftTtl());
        generationStore.release(generation.memberId(), generation.taskId());
        return failed;
    }

    private void validateRequest(final String prompt, final int level) {
        if (prompt == null || prompt.isBlank() || prompt.length() > MAX_PROMPT_LENGTH) {
            throw new ProblemException(ProblemErrorCode.INVALID_PROMPT);
        }
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new ProblemException(ProblemErrorCode.INVALID_PROBLEM_LEVEL);
        }
    }

    private void verifySolvable(final String taskId, final GeneratedProblemResponse generated) {
        boolean correctBeforeSolving = problemExecutionService
                .judgeDraft(taskId, "", generated.getVerifyScript())
                .isCorrect();
        boolean correctAfterSolving = problemExecutionService
                .judgeDraft(taskId, generated.getSolutionScript(), generated.getVerifyScript())
                .isCorrect();

        if (correctBeforeSolving || !correctAfterSolving) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_SOLUTION_VERIFICATION_FAILED);
        }
    }

    private void discardDraft(final String taskId) {
        try {
            problemEnvironmentService.discardDraft(taskId);
            problemExecutionService.discardDraft(taskId);
        } catch (RuntimeException e) {
            log.warn("Failed to discard problem draft. taskId={}", taskId, e);
        }
    }

    private void registerAfterConfirmation(final ProblemGeneration generation, final Problem problem) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(final int status) {
                if (status == STATUS_COMMITTED) {
                    finishConfirmation(generation);
                } else if (status == STATUS_ROLLED_BACK) {
                    cancelConfirmation(generation, problem);
                } else {
                    log.warn("문제 확정 트랜잭션 결과를 알 수 없어 정리하지 않습니다. taskId={}, problemId={}",
                            generation.taskId(), problem.getId());
                }
                unlock(generation.taskId());
            }
        });
    }

    private void finishConfirmation(final ProblemGeneration generation) {
        try {
            generationStore.release(generation.memberId(), generation.taskId());
        } catch (RuntimeException e) {
            log.warn("문제 생성 요청 점유 해제에 실패했습니다. taskId={}", generation.taskId(), e);
        }
        discardDraft(generation.taskId());
    }

    private void cancelConfirmation(final ProblemGeneration generation, final Problem problem) {
        discardPublished(problem);
        try {
            generationStore.save(generation, properties.draftTtl());
        } catch (RuntimeException e) {
            log.warn("확정 취소 후 초안 상태 복구에 실패했습니다. taskId={}", generation.taskId(), e);
        }
    }

    private void unlock(final String taskId) {
        try {
            generationStore.unlock(taskId);
        } catch (RuntimeException e) {
            log.warn("문제 확정 잠금 해제에 실패했습니다. taskId={}", taskId, e);
        }
    }

    private void discardPublished(final Problem problem) {
        try {
            problemEnvironmentService.discard(problem);
            problemExecutionService.discard(problem.getId());
        } catch (RuntimeException e) {
            log.warn("Failed to discard problem environment. problemId={}", problem.getId(), e);
        }
    }
}
