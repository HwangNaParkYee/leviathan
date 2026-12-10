package com.example.leviathan.member.db.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MemberTest {

    @Test
    @DisplayName("일반 회원은 ROLE_MEMBER 권한만 가지고 UUID가 발급된다")
    void member_Authorities() {
        Member member = Member.create("test@test.com", "testUser", "encrypted", "tester", "school");

        assertFalse(member.isAdmin());
        assertNotNull(member.getMemberUuid());
        assertEquals(List.of("ROLE_MEMBER"), member.getRole().getAuthorityNames());
    }

    @Test
    @DisplayName("관리자는 ROLE_ADMIN과 ROLE_MEMBER 권한을 함께 가진다")
    void admin_Authorities() {
        Member admin = Member.createAdmin("admin", "encrypted");

        assertTrue(admin.isAdmin());
        assertEquals(List.of("ROLE_ADMIN", "ROLE_MEMBER"), admin.getRole().getAuthorityNames());
    }

    @Test
    @DisplayName("id가 같으면 동일 회원이다")
    void isSameMember() {
        Member member = memberWithId(1L);

        assertTrue(member.isSameMember(memberWithId(1L)));
        assertFalse(member.isSameMember(memberWithId(2L)));
        assertFalse(member.isSameMember(null));
    }

    @Test
    @DisplayName("탈퇴하면 deletedAt이 기록된다")
    void withDraw() {
        Member member = memberWithId(1L);

        member.withDraw();

        assertNotNull(member.getDeletedAt());
    }

    private Member memberWithId(final Long id) {
        Member member = Member.create("user" + id + "@test.com", "user" + id, "encrypted", "user" + id, null);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
