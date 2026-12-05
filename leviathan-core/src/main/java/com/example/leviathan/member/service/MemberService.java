package com.example.leviathan.member.service;

import com.example.leviathan.member.exception.MemberErrorCode;
import com.example.leviathan.member.exception.MemberException;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.db.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;

    @Transactional
    public Member register(final String email, final String memberId, final String encodedPassword, final String name, final String schoolName) {
        if (memberRepository.existsByMemberId(memberId)) {
            throw new MemberException(MemberErrorCode.MEMBER_ALREADY_REGISTERED);
        }
		return memberRepository.save(Member.create(email, memberId, encodedPassword, name, schoolName));
    }

    @Transactional
    public boolean registerAdminIfAbsent(final String memberId, final String encodedPassword) {
        if (memberRepository.existsByMemberId(memberId)) {
            return false;
        }

        memberRepository.save(Member.createAdmin(memberId, encodedPassword));
        return true;
    }

    @Transactional
    public void withDraw(final Member member) {
		validateWithDraw(member);
		member.withDraw();
    }

	@Transactional
	public void updateInfoAndFlush(final Member member, final String email, final String name, final String schoolName) {
		validateWithDraw(member);
		member.updateInfo(email, name, schoolName);
		memberRepository.flush();
	}

	public Member getMemberId(final Long id) {
		return memberRepository.findById(id)
				.orElseThrow(() -> new MemberException(MemberErrorCode.MEMBER_NOT_FOUND));
	}

	public Member getMemberLoginId(final String memberId) {
		return memberRepository.findByMemberId(memberId)
				.orElseThrow(() -> new MemberException(MemberErrorCode.MEMBER_NOT_FOUND));
	}

	public Member getMemberUuid(final String uuid) {
		return memberRepository.findByMemberUuid(uuid)
				.orElseThrow(() -> new MemberException(MemberErrorCode.MEMBER_NOT_FOUND));
	}

	public Member getMemberEmail(final String email) {
		return memberRepository.findByEmail(email)
				.orElseThrow(() -> new MemberException(MemberErrorCode.MEMBER_NOT_FOUND));
	}

	private void validateWithDraw(final Member member) {
		if(member.getDeletedAt() != null) {
			throw new MemberException(MemberErrorCode.MEMBER_ALREADY_WITHDRAW);
		}
	}
}
