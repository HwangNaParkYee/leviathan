package com.example.leviathan.board.service;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.exception.BoardErrorCode;
import com.example.leviathan.board.exception.BoardException;

import com.example.leviathan.board.db.repository.ProblemQuestionRepository;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionService {

    private final ProblemQuestionRepository problemQuestionRepository;

    public ProblemQuestion getById(final Long articleId) {
        return problemQuestionRepository.findById(articleId)
                .orElseThrow(() -> new BoardException(BoardErrorCode.ARTICLE_NOT_FOUND));
    }

    public List<ProblemQuestion> findAll() {
        return problemQuestionRepository.findAll();
    }

    public List<ProblemQuestion> findByProblem(final Problem problem) {
        return problemQuestionRepository.findByProblemId(problem);
    }

    @Transactional
    public ProblemQuestion write(final Member member, final Problem problem, final String title, final String content, final String code) {
        return problemQuestionRepository.save(ProblemQuestion.create(problem, title, content, code, member));
    }

    @Transactional
    public void update(final Long articleId, final Member member, final String title, final String content, final String code) {
        ProblemQuestion problemQuestion = getById(articleId);

        if (!problemQuestion.isWrittenBy(member)) {
            throw new BoardException(BoardErrorCode.ARTICLE_ACCESS_DENIED);
        }

        problemQuestion.updateArticle(title, content, code);
    }

    @Transactional
    public void delete(final Long articleId, final Member member) {
        ProblemQuestion problemQuestion = getById(articleId);

        if (!member.isAdmin() && !problemQuestion.isWrittenBy(member)) {
            throw new BoardException(BoardErrorCode.ARTICLE_ACCESS_DENIED);
        }

        problemQuestionRepository.delete(problemQuestion);
    }
}
