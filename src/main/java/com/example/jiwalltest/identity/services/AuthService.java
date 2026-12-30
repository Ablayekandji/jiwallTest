package com.example.jiwalltest.identity.services;

import com.example.jiwalltest.identity.dtos.LoginRequest;
import com.example.jiwalltest.identity.dtos.LoginResponse;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;

    public LoginResponse login(LoginRequest request) {
        String phone = normalizeOrBadCredentials(request.phone());
        Authentication authentication = authenticateOrBadCredentials(phone, request.password());
        JiwallUserDetails user = (JiwallUserDetails) authentication.getPrincipal();
        JwtService.GeneratedToken generatedToken = jwtService.generateToken(user);

        return new LoginResponse(
                generatedToken.token(),
                "Bearer",
                generatedToken.expiresAt(),
                currentUserService.toDto(user)
        );
    }

    private Authentication authenticateOrBadCredentials(String phone, String password) {
        try {
            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(phone, password)
            );
        } catch (AuthenticationException exception) {
            throw new BadCredentialsException("Téléphone ou mot de passe incorrect.", exception);
        }
    }

    private String normalizeOrBadCredentials(String rawPhone) {
        try {
            return PhoneNormalizer.normalize(rawPhone);
        } catch (IllegalArgumentException exception) {
            throw new BadCredentialsException("Téléphone ou mot de passe incorrect.", exception);
        }
    }
}
