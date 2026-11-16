package com.studyflow.AI.controller;

import com.studyflow.AI.service.OllamaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/test")
public class TestController {

    private final OllamaService ollamaService;

    @GetMapping
    public String test() {

        return ollamaService.generateSummary(
                """
                Spring Boot é um framework Java que
                simplifica o desenvolvimento de APIs.
                """
        );
    }
}
