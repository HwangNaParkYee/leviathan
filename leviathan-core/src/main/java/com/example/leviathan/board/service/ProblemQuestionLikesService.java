package com.example.leviathan.board.service;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.db.entity.ProblemQuestionLikes;
import com.example.leviathan.board.db.repository.ProblemQuestionLikesRepository;
import com.example.leviathan.member.db.entity.Member;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionLikesService {

    private final ProblemQuestionLikesRepository problemQuestionLikesRepository;

    @Transactional
    public boolean toggle(final Member member, final ProblemQuestion problemQuestion) {
        Optional<ProblemQuestionLikes> articleLikes = problemQuestionLikesRepository.findByProblemQuestionIdAndMemberId(problemQuestion.getId(), member.getId());

        if (articleLikes.isPresent()) {
            problemQuestionLikesRepository.delete(articleLikes.get());
            return false;
        }
        problemQuestionLikesRepository.save(ProblemQuestionLikes.create(problemQuestion, member));
        return true;
    }

    public Long count(final ProblemQuestion problemQuestion) {
        return problemQuestionLikesRepository.countByProblemQuestionId(problemQuestion.getId());
    }

    public boolean isLiked(final Member member, final ProblemQuestion problemQuestion) {
        return problemQuestionLikesRepository.findByProblemQuestionIdAndMemberId(problemQuestion.getId(), member.getId()).isPresent();
    }
}
