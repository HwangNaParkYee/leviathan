package com.example.leviathan.problem.facade;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.problem.controller.request.UserPromptRequest;
import com.example.leviathan.problem.service.ProblemGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromptFacade {

    private final ProblemGenerationService problemGenerationService;
    private final MemberService memberService;

    public GeneratedProblemResponse generateProblem(final UserPromptRequest dto) {
        return problemGenerationService.preview(dto.prompt(), dto.level());
    }

    @Transactional
    public Long savePromptProblem(final UserPromptRequest dto, final String memberId) {
        if (!problemGenerationService.isValidTopic(dto.prompt())) {
            throw new ProblemException(ProblemErrorCode.INVALID_PROMPT);
        }

        Member member = memberService.findByLoginId(memberId);

        return problemGenerationService.generate(member, dto.prompt(), dto.level()).getId();
    }
}
