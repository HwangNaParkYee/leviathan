package com.example.leviathan.problem.service;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.AIService;
import com.example.leviathan.problem.db.repository.ProblemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemGenerationService {

    private final ProblemRepository problemRepository;
    private final AIService aiService;
    private final ProblemExecutionService problemExecutionService;
    private final ProblemVerificationService problemVerificationService;

    public boolean isValidTopic(final String topic) {
        return aiService.isValidTopic(topic);
    }

    public GeneratedProblemResponse preview(final String topic, final int level) {
        return aiService.generate(topic, level);
    }

    @Transactional
    public Problem generate(final Member member, final String topic, final int level) {
        GeneratedProblemResponse generated = aiService.generate(topic, level);

        Problem problem = Problem.fromGenerated(generated, member);
        problemRepository.save(problem);
        problemVerificationService.register(problem, generated.getVerifyScript());

        problemExecutionService.prepare(problem.getId(), generated.getDockerfile());

        return problem;
    }

    public List<Problem> findGeneratedBy(final Member member) {
        return problemRepository.findAllByMember(member);
    }
}
