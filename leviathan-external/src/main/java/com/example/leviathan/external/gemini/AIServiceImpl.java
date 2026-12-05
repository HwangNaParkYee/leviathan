package com.example.leviathan.external.gemini;

import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan._common.service.AIService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AIServiceImpl implements AIService {
    private final RestTemplate restTemplate;

    @Value("${gemini.baseurl}")
    private String baseUrl;

    @Value("${gemini.api-key}")
    private String apiKey;

    // 생성자 직접 정의
    public AIServiceImpl(final RestTemplateBuilder builder) {
        this.restTemplate = builder.build();
    }



    @Override
    public GeneratedProblemResponse generate(final String topic, final int requestedLevel) {
        // ✅ 1단계: 문제 개요 생성
        String initialPrompt = buildInitialPrompt(topic, requestedLevel);

        GeminiRequest firstRequest = new GeminiRequest(
                List.of(new GeminiRequest.Content(
                        List.of(new GeminiRequest.Part(initialPrompt))
                ))
        );

        String url = baseUrl + "/v1beta/models/gemini-1.5-flash:generateContent?key=" + apiKey;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<GeminiRequest> entity = new HttpEntity<>(firstRequest, headers);

        ResponseEntity<GeminiResponse> response = restTemplate.postForEntity(url, entity, GeminiResponse.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Gemini API 호출 실패: " + response.getStatusCode());
        }

        String firstContent = response.getBody().getCandidates().get(0).getContent().getParts().get(0).getText();

        String title = extractBlock(firstContent, "\\[Title\\](.*?)\\[", 1).trim();
        String problemQuestion = extractBlock(firstContent, "\\[Question\\](.*?)\\[", 1).trim();
        String hint = extractBlock(firstContent, "\\[Hint\\](.*?)\\[", 1).trim();
        String levelStr = extractBlock(firstContent, "\\[Level\\]\\s*(\\d+)", 1).trim();
        int level = Integer.parseInt(levelStr);

        // ✅ 2단계: Dockerfile & verify.sh 생성
        String envPrompt = buildEnvironmentPrompt(problemQuestion);
        GeminiRequest secondRequest = new GeminiRequest(
                List.of(new GeminiRequest.Content(
                        List.of(new GeminiRequest.Part(envPrompt))
                ))
        );

        HttpEntity<GeminiRequest> secondEntity = new HttpEntity<>(secondRequest, headers);
        ResponseEntity<GeminiResponse> secondResponse = restTemplate.postForEntity(url, secondEntity, GeminiResponse.class);

        if (!secondResponse.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Gemini API 2단계 호출 실패: " + secondResponse.getStatusCode());
        }

        String secondContent = secondResponse.getBody().getCandidates().get(0).getContent().getParts().get(0).getText();

        System.out.println("===== 전체 응답 =====");
        System.out.println(secondContent);

        String dockerfile = extractCodeBlock(secondContent, "\\[Dockerfile\\]", "dockerfile");
        System.out.println("===== Dockerfile =====");
        System.out.println(dockerfile);

        String verifyScript = extractCodeBlock(secondContent, "\\[verify\\.sh\\]", "bash");

        if (dockerfile.isBlank() || verifyScript.isBlank()) {
            throw new RuntimeException("Gemini 응답에서 Dockerfile 또는 verify.sh를 찾지 못했습니다.");
        }

        return new GeneratedProblemResponse(title, problemQuestion, hint, level, dockerfile, verifyScript);
    }

    @Override
    public boolean isValidTopic(final String topic) {
        String filterPrompt = """
            당신은 리눅스 온라인 저지 문제를 만드는 AI입니다.
            
            [역할]
            - 당신의 유일한 임무는 '리눅스 명령어'와 직접 관련된 문제만을 만들 수 있도록 요청을 필터링하는 것입니다.
            
            [사용자 요청]
            "%s"
            
            [판단 기준]
            - 오직 리눅스 명령어(Bash 포함)로 터미널에서 실행 가능한 작업에 **직접적으로 관련된 요청**만 'YES'로 판단합니다.
            - 예: `touch`, `cd`, `ls`, `chmod`, `grep`, `ps`, `kill`, `cat`, `mkdir`, `rm`, `top`, `whoami`, `find`, `echo` 등
            
            [부적절 예시 — 모두 NO]
            - 정치, 뉴스, 사회, 감정 표현, 문장 생성, 상식 질문, 고양이, 농담, 인공지능, GPT 질문, 자연어 처리, 수학 문제, 파이썬, 자바 등
            - 리눅스와 관련된 것처럼 보이지만 **명령어 기반 문제로 만들 수 없는** 애매한 요청
            
            [출력 규칙]
            - 조건을 만족하면 "YES"
            - 하나라도 어긋나면 이유 불문하고 "NO"
            - 반드시 대답은 "YES" 또는 "NO"만 출력 (그 외 설명 금지)
        """.formatted(topic);

        GeminiRequest request = new GeminiRequest(
                List.of(new GeminiRequest.Content(
                        List.of(new GeminiRequest.Part(filterPrompt))
                ))
        );

        String url = baseUrl + "/v1beta/models/gemini-1.5-flash:generateContent?key=" + apiKey;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<GeminiRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<GeminiResponse> response = restTemplate.postForEntity(
                url, entity, GeminiResponse.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Gemini API 호출 실패: " + response.getStatusCode());
        }

        String content = response.getBody()
                .getCandidates().get(0)
                .getContent().getParts().get(0)
                .getText()
                .trim();


        System.out.println("[Gemini 필터 응답] content = " + content);

        return content.equalsIgnoreCase("YES");
    }

    private String buildInitialPrompt(final String topic, final int level) {
        return """
        당신은 리눅스 문제 출제자입니다.
        
        주제: "%s"
        난이도: %d
        
        
            아래 조건에 따라 사용자가 지정한 난이도(1~5)와 요청사항에 맞는 Linux 문제를 생성하세요.
        
            - 문제는 [Title], [Question], [Hint], [Level] 4개 항목만 출력하세요. 
            - Question은 최대 245자 이내로 간결하게 작성하세요. 
            - Level은 사용자가 준 1~5 숫자 중 하나로 설정하세요. 
            - 문제에 등장하는 모든 초기 파일과 디렉토리는 Dockerfile 내에서 반드시 생성 또는 복사해야 합니다. 
            - 문제 설명에 “특정 명령어 사용 금지” 같은 제약사항은 포함하지 마세요. 
            - 사용자가 문제 해결에 사용할 수 있는 명령어는 기본적인 Linux 명령어(`cd`, `mkdir`, `touch`, `ls`, `pwd` 등) 범위 내이며, 특별한 제한은 두지 않습니다. 
            - 문제 난이도와 요청 내용에 맞게 문제 설명과 힌트를 적절히 조절하세요. 
            - 문제 제목(Title)은 문제 내용과 난이도를 함축하는 간단한 문장으로 작성하세요. 
            - 정답 여부는 사용자가 작업을 마친 뒤의 최종 상태(파일, 디렉토리, 권한, 소유자, 파일 내용)만으로 판단할 수 있어야 합니다. 
            - 화면 출력으로 답하는 문제는 만들지 마세요. 출력이 필요하면 결과를 특정 파일에 저장하도록 문제에 명시하세요. (예: 결과를 /home/result.txt 에 저장하세요) 
            - 미리 실행 중인 프로세스가 있어야 하는 문제(프로세스 종료 등)는 만들지 마세요. 
        

        다음 형식으로 문제의 개요만 작성하세요:

        [Title]
        문제 제목

        [Question]
        문제 본문 설명

        [Hint]
        문제 풀이 힌트

        [Level]
        난이도 (1~5 숫자만)
        """.formatted(topic, level);
    }


    private String buildEnvironmentPrompt(final String problemQuestion) {
        return """
    당신은 리눅스 문제 출제자입니다.

    아래는 문제 예시와 그에 따른 Dockerfile, verify.sh입니다.

    [예시 Question]
    현재 작업 디렉토리에는 "a.txt" 파일이 존재합니다.
    "dir1"이라는 디렉토리가 이미 생성되어 있습니다.
    "dir1" 디렉토리 안으로 "a.txt" 파일을 이동시키는 명령어를 입력하세요.

    [예시 Dockerfile]
    ```dockerfile
    FROM ubuntu:latest
    # 문제 해결 및 정답 검증에 필요한 명령어가 포함된 패키지만 선별적으로 설치하세요( ps는 procps 를 설치해야 합니다. )
    RUN apt-get update && apt-get install -y bash
    # 초기 파일 및 디렉토리 생성 (문제 설명에 맞게 작성)
    RUN mkdir -p /home/dir1
    RUN echo "초기 내용" > /home/a.txt
    WORKDIR /home
    ```

    [예시 verify.sh]
    ```bash
    #!/bin/bash
    # dir1 안에 a.txt 가 있고, 원래 위치에는 없어야 정답
    if [ -f /home/dir1/a.txt ] && [ ! -e /home/a.txt ]; then
        echo "맞았습니다!"
        exit 3
    else
        echo "틀렸습니다."
        exit 1
    fi
    ```

    이제 아래 [Question]에 해당하는 문제에 맞는 [Dockerfile]과 [verify.sh]를
    반드시 위 예시처럼 정확히 다음 형식으로 출력해주세요.

    [Dockerfile]
    ```dockerfile
    (여기에 Dockerfile 내용)
    ```

    [verify.sh]
    ```bash
    (여기에 verify.sh 내용)
    ```

    이외의 추가 설명이나 텍스트는 포함하지 말고, 꼭 위 형식만 정확하게 출력해주세요.

    동작 방식은 다음과 같습니다.

    - 사용자는 이 이미지로 만든 컨테이너 안에서 여러 번에 걸쳐 직접 명령어를 실행합니다.
    - 사용자가 채점을 요청하면 verify.sh 가 그 컨테이너 안에서 실행되어 현재 상태를 검사합니다.

    Dockerfile은 다음 조건을 반드시 지켜 작성하세요:

    - 문제에 등장하는 모든 초기 파일과 디렉토리를 Dockerfile 안에서 생성하세요.
    - verify.sh 를 COPY 하거나 이미지 안에 포함하지 마세요.
    - CMD, ENTRYPOINT 를 작성하지 마세요.

    verify.sh는 다음 조건을 반드시 지켜 작성하세요:

    - 사용자 명령어를 실행하지 마세요. USER_COMMANDS 변수나 eval 을 사용하지 마세요.
    - 사용자가 작업을 마친 뒤의 최종 상태(파일, 디렉토리, 권한, 소유자, 파일 내용)만 검사하세요.
    - 아무 작업도 하지 않은 초기 상태에서는 반드시 오답이어야 합니다.
    - 경로는 모두 절대 경로로 작성하세요.
    - read 명령어나 사용자 입력을 기다리는 코드는 절대 사용하지 마세요.
    - 컨테이너의 상태를 변경하지 마세요. (파일 생성, 수정, 삭제 금지)
    - 정답이면 "맞았습니다!" 를 출력하고 exit 3, 오답이면 "틀렸습니다." 를 출력하고 exit 1 하세요.

    [Question]
    %s
    """.formatted(problemQuestion);
    }


    private String extractBlock(final String text, final String regex, final int group) {
        Pattern pattern = Pattern.compile(regex, Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(group);
        }
        return "";
    }

    private String extractCodeBlock(final String text, final String sectionTitle, final String language) {
        String regex = sectionTitle + "\\s*```" + language + "\\s*(.*?)```";
        Pattern pattern = Pattern.compile(regex, Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
    }
}
