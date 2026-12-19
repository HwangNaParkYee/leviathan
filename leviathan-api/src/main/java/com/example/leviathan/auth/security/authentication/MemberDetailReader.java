package com.example.leviathan.auth.security.authentication;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MemberDetailReader implements UserDetailsService {

	private static final String UNUSED_PASSWORD = "unused";

	private final MemberService memberService;

	@Override
	public UserDetails loadUserByUsername(final String memberUuid) {
		Member member = memberService.getMemberUuid(memberUuid);

		if (member.getDeletedAt() != null) {
			throw new AuthException(AuthErrorCode.INVALID_TOKEN);
		}

		return new User(String.valueOf(member.getId()), UNUSED_PASSWORD, MemberRoleConverter.toGrantedAuthorities(member.getRole()));
	}
}
