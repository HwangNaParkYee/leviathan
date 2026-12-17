package com.example.leviathan.review.service;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan.problem.service.ProblemEnvironmentService;
import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.db.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final ProblemExecutionService problemExecutionService;
    private final ReviewRepository reviewRepository;
    private final ProblemEnvironmentService problemEnvironmentService;

    public void start(final Member member, final Problem problem) {
        problemExecutionService.start(member.getId(), problem.getId());
    }

    public void stop(final Member member) {
        problemExecutionService.stop(member.getId());
    }

    public ExecutionResponse run(final Member member, final Problem problem, final String command, final String typedCommand) {
        return problemExecutionService.run(member.getId(), problem.getId(), command, typedCommand);
    }

    public Review submit(final Member member, final Problem problem) {
        String verifyScript = problemEnvironmentService.getVerifyScript(problem);
        ExecutionResponse result = problemExecutionService.judge(member.getId(), problem.getId(), verifyScript);
        String commandHistory = problemExecutionService.findCommandHistory(member.getId());
        return reviewRepository.save(Review.submit(problem, member, commandHistory, result.isCorrect()));
    }
}
