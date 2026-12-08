package com.example.leviathan.problem.service;

import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.entity.ProblemVerification;
import com.example.leviathan.problem.db.repository.ProblemVerificationRepository;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemVerificationService {

    private final ProblemVerificationRepository problemVerificationRepository;

    public String getScript(final Problem problem) {
        return problemVerificationRepository.findByProblem(problem)
                .map(ProblemVerification::getScript)
                .orElseThrow(() -> new ProblemException(ProblemErrorCode.PROBLEM_VERIFICATION_NOT_FOUND));
    }
}
