package com.example.leviathan.board.service;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.exception.BoardErrorCode;
import com.example.leviathan.board.exception.BoardException;

import com.example.leviathan.board.db.entity.ProblemQuestionComment;
import com.example.leviathan.board.db.repository.ProblemQuestionCommentRepository;
import com.example.leviathan.member.db.entity.Member;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionCommentService {

    private final ProblemQuestionCommentRepository problemQuestionCommentRepository;

    public ProblemQuestionComment getById(final Long commentId) {
        return problemQuestionCommentRepository.findById(commentId)
                .orElseThrow(() -> new BoardException(BoardErrorCode.COMMENT_NOT_FOUND));
    }

    public List<ProblemQuestionComment> findByArticle(final ProblemQuestion problemQuestion) {
        return problemQuestionCommentRepository.findByProblemQuestionId(problemQuestion);
    }

    public Long countByArticle(final ProblemQuestion problemQuestion) {
        return problemQuestionCommentRepository.countByProblemQuestionId(problemQuestion);
    }

    @Transactional
    public ProblemQuestionComment write(final Member member, final ProblemQuestion problemQuestion, final String content) {
        return problemQuestionCommentRepository.save(ProblemQuestionComment.create(problemQuestion, member, content));
    }

    @Transactional
    public ProblemQuestionComment edit(final Long commentId, final Member member, final String content) {
        ProblemQuestionComment problemQuestionComment = getById(commentId);

        if (!problemQuestionComment.isWrittenBy(member)) {
            throw new BoardException(BoardErrorCode.COMMENT_ACCESS_DENIED);
        }

        problemQuestionComment.edit(content);
        return problemQuestionComment;
    }

    @Transactional
    public void delete(final Long commentId, final Member member) {
        ProblemQuestionComment problemQuestionComment = getById(commentId);

        if (!member.isAdmin() && !problemQuestionComment.isWrittenBy(member)) {
            throw new BoardException(BoardErrorCode.COMMENT_ACCESS_DENIED);
        }

        problemQuestionCommentRepository.delete(problemQuestionComment);
    }
}
