package com.example.leviathan.auth.security.authentication;

import com.example.leviathan.member.db.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;

public final class MemberRoleConverter {

    private MemberRoleConverter() {
    }

    public static Collection<? extends GrantedAuthority> toGrantedAuthorities(final Role role) {
        return role.getAuthorityNames().stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }
}
