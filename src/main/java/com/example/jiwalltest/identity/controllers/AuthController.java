package com.example.jiwalltest.identity.controllers;

import com.example.jiwalltest.identity.dtos.CurrentUserDto;
import com.example.jiwalltest.identity.dtos.LoginRequest;
import com.example.jiwalltest.identity.dtos.LoginResponse;
import com.example.jiwalltest.identity.services.AuthService;
import com.example.jiwalltest.identity.services.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public CurrentUserDto me() {
        return currentUserService.getCurrentUserDto();
    }
}
