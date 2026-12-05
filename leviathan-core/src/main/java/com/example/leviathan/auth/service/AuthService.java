package com.example.leviathan.auth.service;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.util.PasswordValidator;
import com.example.leviathan.member.db.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

	private final MemberRepository memberRepository;

	public void validateCondition(final String password, final String memberId, final String email) {
		PasswordValidator.validatePasswordFormat(password);
		checkAlreadyRegistered(memberId, email);
	}

	private void checkAlreadyRegistered(final String memberId, final String email) {
		if (memberRepository.existsByMemberId(memberId) || (email != null && memberRepository.existsByEmail(email))) {
			throw new AuthException(AuthErrorCode.MEMBER_ALREADY_REGISTERED);
		}
	}
}