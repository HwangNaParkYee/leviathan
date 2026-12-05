package com.example.leviathan.problem.service;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.ProblemLikes;
import com.example.leviathan.problem.db.repository.ProblemLikesRepository;
import com.example.leviathan.problem.db.entity.Problem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemLikesService {

    private final ProblemLikesRepository problemLikesRepository;

    @Transactional
    public boolean toggle(final Member member, final Problem problem) {
        Optional<ProblemLikes> favorite = problemLikesRepository.findByProblemIdAndMemberId(problem, member);

        if (favorite.isPresent()) {
            problemLikesRepository.delete(favorite.get());
            return false;
        }
        problemLikesRepository.save(ProblemLikes.create(problem, member));
        return true;
    }

    public Long count(final Problem problem) {
        return problemLikesRepository.countByProblemId(problem);
    }

    public boolean isLiked(final Member member, final Problem problem) {
        return problemLikesRepository.findByProblemIdAndMemberId(problem, member).isPresent();
    }

    public List<Problem> findLikedProblems(final Member member) {
        return problemLikesRepository.findByMemberId(member).stream()
                .map(ProblemLikes::getProblemId)
                .toList();
    }
}
