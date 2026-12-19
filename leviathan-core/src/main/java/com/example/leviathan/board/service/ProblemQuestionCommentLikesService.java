package com.example.leviathan.board.service;

import com.example.leviathan.board.db.entity.ProblemQuestionComment;
import com.example.leviathan.board.db.entity.ProblemQuestionCommentLikes;
import com.example.leviathan.board.db.repository.ProblemQuestionCommentLikesRepository;
import com.example.leviathan.member.db.entity.Member;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionCommentLikesService {

    private final ProblemQuestionCommentLikesRepository problemQuestionCommentLikesRepository;

    @Transactional
    public boolean toggle(final Member member, final ProblemQuestionComment problemQuestionComment) {
        return problemQuestionCommentLikesRepository.findByCommentAndMember(problemQuestionComment, member)
                .map(like -> {
                    problemQuestionCommentLikesRepository.delete(like);
                    return false;
                })
                .orElseGet(() -> {
                    problemQuestionCommentLikesRepository.save(ProblemQuestionCommentLikes.create(problemQuestionComment, member));
                    return true;
                });
    }

    public boolean isLiked(final Member member, final ProblemQuestionComment problemQuestionComment) {
        return problemQuestionCommentLikesRepository.findByCommentAndMember(problemQuestionComment, member).isPresent();
    }

    public long count(final ProblemQuestionComment problemQuestionComment) {
        return problemQuestionCommentLikesRepository.countByComment(problemQuestionComment);
    }
}
