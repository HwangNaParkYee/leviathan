package com.example.leviathan.member.service;

import com.example.leviathan.member.exception.MemberErrorCode;
import com.example.leviathan.member.exception.MemberException;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.db.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private MemberService memberService;

    @Test
    @DisplayName("회원가입 성공")
    void register_Success() {
        when(memberRepository.existsByMemberId("testUser")).thenReturn(false);
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Member member = memberService.register("test@test.com", "testUser", "encrypted", "tester", "school");

        assertEquals("testUser", member.getMemberId());
        assertEquals("test@test.com", member.getEmail());
        assertEquals("encrypted", member.getPassword());
        assertFalse(member.isAdmin());
    }

    @Test
    @DisplayName("이미 사용 중인 ID로는 가입할 수 없다")
    void register_Fail_Duplicate() {
        when(memberRepository.existsByMemberId("duplicateUser")).thenReturn(true);

        MemberException e = assertThrows(MemberException.class,
                () -> memberService.register("test@test.com", "duplicateUser", "encrypted", "tester", "school"));

        assertEquals(MemberErrorCode.MEMBER_ALREADY_REGISTERED, e.getErrorCode());
        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("관리자 계정은 없을 때만 생성한다")
    void registerAdminIfAbsent() {
        when(memberRepository.existsByMemberId("admin")).thenReturn(false, true);

        assertTrue(memberService.registerAdminIfAbsent("admin", "encrypted"));
        assertFalse(memberService.registerAdminIfAbsent("admin", "encrypted"));
        verify(memberRepository, times(1)).save(any(Member.class));
    }

    @Test
    @DisplayName("없는 회원을 조회하면 MEMBER_NOT_FOUND")
    void getMemberId_NotFound() {
        when(memberRepository.findById(1L)).thenReturn(Optional.empty());

        MemberException e = assertThrows(MemberException.class, () -> memberService.getMemberId(1L));

        assertEquals(MemberErrorCode.MEMBER_NOT_FOUND, e.getErrorCode());
    }

    @Test
    @DisplayName("이미 탈퇴한 회원은 다시 탈퇴할 수 없다")
    void withDraw_Twice() {
        Member member = Member.create("test@test.com", "testUser", "encrypted", "tester", "school");

        memberService.withDraw(member);
        MemberException e = assertThrows(MemberException.class, () -> memberService.withDraw(member));

        assertNotNull(member.getDeletedAt());
        assertEquals(MemberErrorCode.MEMBER_ALREADY_WITHDRAW, e.getErrorCode());
    }
}
