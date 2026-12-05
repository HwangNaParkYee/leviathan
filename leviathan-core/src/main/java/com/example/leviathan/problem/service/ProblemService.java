package com.example.leviathan.problem.service;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;

import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.repository.ProblemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemService {

    private final ProblemRepository problemRepository;

    public Problem getProblem(final Long problemId) {
        return problemRepository.findById(problemId)
				.orElseThrow(() -> new ProblemException(ProblemErrorCode.PROBLEM_NOT_FOUND));
    }

    public List<Problem> findAll() {
        return problemRepository.findAll();
    }

    @Transactional
    public void create(final Member member, final String title, final String content, final String hint, final int lv) {
		problemRepository.save(Problem.create(member, title, content, hint, lv));
    }

	@Transactional
	public void delete(final Member member, final Long problemId) {
		Problem problem = getProblem(problemId);
		validateEditable(member, problem);

		problemRepository.delete(problem);
	}

    @Transactional
    public void update(final Member member, final Long problemId, final String title, final String content, final String hint, final int lv) {
        Problem problem = getProblem(problemId);
        validateEditable(member, problem);

        problem.update(title, content, hint, lv);
    }

    private void validateEditable(final Member member, final Problem problem) {
        if (!member.isAdmin() && !problem.isCreatedBy(member)) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_NOT_MINE);
        }
    }
}
