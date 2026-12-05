package com.example.leviathan.problem.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.problem.facade.ProblemFacade;
import com.example.leviathan.problem.facade.response.ProblemLikeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/problem_likes")
@RequiredArgsConstructor
public class ProblemLikesController implements ProblemLikesApi {

    private final ProblemFacade problemFacade;

    @Override
    @PostMapping("/{problemId}")
    public ResponseEntity<LeviathanResponse<String>> toggleProblemLike(@PathVariable final Long problemId, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.likeUpProblem(memberId, problemId)));
    }

    @Override
    @GetMapping("/count/{problemId}")
    public ResponseEntity<LeviathanResponse<Long>> getProblemLikeCount(@PathVariable final Long problemId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.getProblemLikeCount(problemId)));
    }

    @Override
    @GetMapping("/likeCheck/{problemId}")
    public ResponseEntity<LeviathanResponse<Boolean>> checkProblemLike(@PathVariable final Long problemId, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.checkProblemLike(problemId, memberId)));
    }

    @Override
    @GetMapping("/user-liked")
    public ResponseEntity<LeviathanResponse<List<ProblemLikeResponse>>> getUserLikedProblems(@LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.getUserLikedProblems(memberId)));
    }
}
