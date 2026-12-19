package com.example.leviathan.auth.security;

import com.example.leviathan.auth.service.JwtTokenService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:errorstatus;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379",
        "security.jwt.token.secret-key=dGVzdC1vbmx5LXNlY3JldC1rZXktZm9yLWp3dC1zaWduaW5nLTMyYg==",
        "security.jwt.token.access-token-expiration=1800000",
        "security.jwt.token.refresh-token-expiration=1209600000",
        "aws.ecr.region=ap-northeast-2",
        "aws.ecr.repository=leviathan-problems-test"
})
@Import(ErrorResponseStatusTest.BoomController.class)
class ErrorResponseStatusTest {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private MemberService memberService;

    @Autowired
    private JwtTokenService jwtTokenService;

    private HttpHeaders authorized;

    @BeforeEach
    void setUp() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        Member member = memberService.register(unique + "@test.com", unique, "encrypted", "tester", null);

        authorized = new HttpHeaders();
        authorized.setBearerAuth(jwtTokenService.generateTokens(member.getMemberUuid()).accessToken());
        authorized.setContentType(MediaType.APPLICATION_JSON);
    }

    @Test
    @DisplayName("컨트롤러에서 예상 못 한 예외가 나면 500과 고정 메시지를 내려준다")
    void unexpectedException() {
        ResponseEntity<Map> response = rest.exchange("/api/test/boom", HttpMethod.GET, new HttpEntity<>(authorized), Map.class);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("FAIL-500", response.getBody().get("code"));
        assertEquals("서버 내부 오류가 발생했습니다.", response.getBody().get("message"));
    }

    @Test
    @DisplayName("없는 경로는 401이 아니라 404로 내려간다")
    void notFound() {
        ResponseEntity<Map> response = rest.exchange("/api/no-such-path", HttpMethod.GET, new HttpEntity<>(authorized), Map.class);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("FAIL-404", response.getBody().get("code"));
    }

    @Test
    @DisplayName("잘못된 JSON은 400으로 내려간다")
    void malformedJson() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<Map> response = rest.exchange("/api/login", HttpMethod.POST, new HttpEntity<>("{not json", headers), Map.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("FAIL-400", response.getBody().get("code"));
    }

    @Test
    @DisplayName("지원하지 않는 메서드는 405로 내려간다")
    void methodNotAllowed() {
        ResponseEntity<Map> response = rest.exchange("/api/login", HttpMethod.GET, HttpEntity.EMPTY, Map.class);

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals("FAIL-405", response.getBody().get("code"));
    }

    @TestConfiguration
    @RestController
    static class BoomController {

        @GetMapping("/api/test/boom")
        String boom() {
            throw new IllegalStateException("internal detail that must not leak");
        }
    }
}
