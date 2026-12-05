package com.example.leviathan.auth.security.config;

import java.util.stream.Stream;

public final class SecurityWhitelist {

    static final String[] AUTH_WHITELIST = {
            "/api/signUp",
            "/api/login",
            "/api/reissue"
    };

    static final String[] BUSINESS_WHITELIST = {
            "/api/public/findByAllProblem",
            "/api/prompt",
            "/api/comments/article/{articleId}",
            "/api/reviews/all",
            "/api/reviews/problem/{problemId}",
            "/api/reviews/problem-statistics/{problemId}"
    };

    static final String[] SWAGGER_WHITELIST = {
            "/swagger-ui/**",
            "/v3/api-docs/**"
    };

    private static final String[] ALL_WHITELIST = Stream.of(AUTH_WHITELIST, BUSINESS_WHITELIST, SWAGGER_WHITELIST)
            .flatMap(Stream::of)
            .toArray(String[]::new);

    private SecurityWhitelist() {
    }

    public static String[] getAllWhitelistPaths() {
        return ALL_WHITELIST.clone();
    }
}
