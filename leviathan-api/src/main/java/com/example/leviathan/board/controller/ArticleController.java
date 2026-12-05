package com.example.leviathan.board.controller;

import com.example.leviathan.board.controller.request.SaveArticleRequest;
import com.example.leviathan.board.controller.request.UpdateArticleRequest;
import com.example.leviathan.board.facade.ProblemQuestionFacade;
import com.example.leviathan.board.facade.response.FindByAllArticleResponse;
import com.example.leviathan.board.facade.response.FindByArticleResponse;
import com.example.leviathan.board.facade.response.FindByProblemResponse;
import com.example.leviathan.board.facade.response.SaveArticleResponse;
import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class ArticleController implements ArticleApi {

    private final ProblemQuestionFacade problemQuestionFacade;

    @Override
    @GetMapping("/findByAll")
    public ResponseEntity<LeviathanResponse<List<FindByAllArticleResponse>>> findByAll() {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionFacade.findByAllArticle()));
    }

    @Override
    @GetMapping("/get/{articleId}")
    public ResponseEntity<LeviathanResponse<FindByArticleResponse>> getArticle(@PathVariable final Long articleId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionFacade.findByArticle(articleId)));
    }

    @Override
    @GetMapping("/findByProblemId/{problemId}")
    public ResponseEntity<LeviathanResponse<List<FindByProblemResponse>>> findByProblemId(@PathVariable final Long problemId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionFacade.findByProblemId(problemId)));
    }

    @Override
    @PostMapping("/save")
    public ResponseEntity<LeviathanResponse<SaveArticleResponse>> save(@RequestBody final SaveArticleRequest dto, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionFacade.saveArticle(memberId, dto)));
    }

    @Override
    @PutMapping("/update/{articleId}")
    public ResponseEntity<LeviathanResponse<String>> update(@PathVariable final Long articleId, @RequestBody final UpdateArticleRequest dto, @LoginId final String memberId) {
        problemQuestionFacade.updateArticle(memberId, dto, articleId);
        return ResponseEntity.ok().body(LeviathanResponse.success("게시물이 수정되었습니다."));
    }

    @Override
    @DeleteMapping("/delete/{articleId}")
    public ResponseEntity<LeviathanResponse<Void>> deleteArticle(@PathVariable final Long articleId, @LoginId final String memberId) {
        problemQuestionFacade.deleteArticle(memberId, articleId);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }
}
