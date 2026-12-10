package com.example.leviathan._common.service.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedProblemResponse {
    private String title;
    private String question;
    private String hint;
    private int level;

    private String dockerfile;
    private String verifyScript;
    private String solutionScript;
}
