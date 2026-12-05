package com.example.leviathan.member.db.entity;

import com.example.leviathan._common.domain.BaseTimeEntity;
import com.example.leviathan.member.db.enums.Role;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {

	@Column(nullable = false, unique = true)
	private String memberUuid;

    @Column(unique = true)  // 유니크 제약 조건 추가
    private String memberId;

	@Column(unique = true)
	private String email;

	@Column(nullable = false)
    private String password;

	@Column(nullable = false)
	private String name;

	private String schoolName;

    @Enumerated(EnumType.STRING)
	@Column(nullable = false)
    private Role role = Role.ROLE_MEMBER;

	private Instant deletedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Member(final String email, final String memberUuid, final String memberId, final String password, final String name, final String schoolName, final Role role) {
		this.email = email;
		this.memberUuid = memberUuid;
		this.memberId = memberId;
		this.password = password;
		this.schoolName = schoolName;
		this.name = name;
		this.role = role;
	}

	public static Member create(final String email, final String memberId, final String password, final String name, final String schoolName) {
		return Member.builder()
				.email(email)
				.memberUuid(UUID.randomUUID().toString())
				.memberId(memberId)
				.password(password)
				.name(name)
				.schoolName(schoolName)
				.role(Role.ROLE_MEMBER)
				.build();
	}

    public static Member createAdmin(final String memberId, final String password) {
		return new Member(null, UUID.randomUUID().toString(), memberId, password, "관리자", null, Role.ROLE_ADMIN);
    }

    public boolean isAdmin() {
        return role == Role.ROLE_ADMIN;
    }

    public boolean isSameMember(final Member other) {
        return other != null && getId() != null && getId().equals(other.getId());
    }

	public void updatePassword(final String password) {
		this.password = password;
	}

	public void updateInfo(final String email, final String name, final String schoolName) {
		this.email = email;
		this.name = name;
		this.schoolName = schoolName;
	}

	public void withDraw() {
		deletedAt = Instant.now();
	}
}
