package com.example.leviathan.member.controller.request;

public record SignUpRequest(
        String email,
        String memberId,
        String password,
        String name,
        String schoolName
) {
}
