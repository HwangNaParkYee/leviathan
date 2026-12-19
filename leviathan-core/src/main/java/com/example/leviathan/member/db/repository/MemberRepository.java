package com.example.leviathan.member.db.repository;

import com.example.leviathan.member.db.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    boolean existsByMemberId(final String memberId);

	Optional<Member> findByMemberId(final String memberId);

	Optional<Member> findByMemberUuid(final String memberUuid);

	Optional<Member> findByEmail(final String email);

	boolean existsByEmail(final String email);
}
