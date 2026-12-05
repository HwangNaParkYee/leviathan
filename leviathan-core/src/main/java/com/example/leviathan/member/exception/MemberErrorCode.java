package com.example.leviathan.member.exception;

import com.example.leviathan.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MemberErrorCode implements ErrorCode {

    MEMBER_NOT_FOUND("M-40401", "존재하지 않는 회원입니다."),
    MEMBER_ALREADY_REGISTERED("M-40902", "이미 사용 중인 회원 ID입니다."),
    LOGIN_FAILED("M-40003", "아이디 또는 비밀번호가 잘못되었습니다."),
	MEMBER_PASSWORD_EQUAL("M-40004", "이전에 사용했던 비밀번호와 일치합니다 다른 비밀번호로 변경해주세요"),
	MEMBER_ALREADY_WITHDRAW("M-40005", "이미 탈퇴한 사용자입니다."),
	MEMBER_ACCESS_DENIED("M-40306", "해당 회원에 대한 권한이 없습니다.");

    private final String code;
    private final String message;
}
