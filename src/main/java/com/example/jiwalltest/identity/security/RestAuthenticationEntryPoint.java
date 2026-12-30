package com.example.jiwalltest.identity.security;

import com.example.jiwalltest.shared.errors.ApiErrorResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ApiErrorResponseWriter apiErrorResponseWriter;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        String message = authException instanceof InvalidTokenAuthenticationException
                ? "Jeton d'authentification invalide ou expiré."
                : "Authentification requise.";
        apiErrorResponseWriter.write(
                response,
                HttpStatus.UNAUTHORIZED,
                "UNAUTHENTICATED",
                message,
                request.getRequestURI()
        );
    }
}
