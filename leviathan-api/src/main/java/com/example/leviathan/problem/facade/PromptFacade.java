package com.example.leviathan.problem.facade;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import com.example.leviathan.problem.controller.request.UserPromptRequest;
import com.example.leviathan.problem.facade.response.ProblemGenerationConfirmResponse;
import com.example.leviathan.problem.facade.response.ProblemGenerationStatusResponse;
import com.example.leviathan.problem.facade.response.ProblemGenerationTaskResponse;
import com.example.leviathan.problem.service.ProblemGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromptFacade {

    private final ProblemGenerationService problemGenerationService;
    private final MemberService memberService;

    public ProblemGenerationTaskResponse requestProblemGeneration(final UserPromptRequest dto, final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return ProblemGenerationTaskResponse.from(problemGenerationService.request(member, dto.prompt(), dto.level()));
    }

    public ProblemGenerationStatusResponse getProblemGeneration(final String taskId, final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return ProblemGenerationStatusResponse.from(problemGenerationService.get(taskId, member));
    }

    @Transactional
    public ProblemGenerationConfirmResponse confirmProblemGeneration(final String taskId, final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return ProblemGenerationConfirmResponse.from(problemGenerationService.confirm(taskId, member));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void discardProblemGeneration(final String taskId, final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        problemGenerationService.discard(taskId, member);
    }
}
