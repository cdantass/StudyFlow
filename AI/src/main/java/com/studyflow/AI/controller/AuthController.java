package com.studyflow.AI.controller;

import com.studyflow.AI.dto.auth.LoginRequest;
import com.studyflow.AI.dto.auth.LoginResponse;
import com.studyflow.AI.security.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthService service;

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request
    ) {

        return service.login(
                request
        );
    }
}