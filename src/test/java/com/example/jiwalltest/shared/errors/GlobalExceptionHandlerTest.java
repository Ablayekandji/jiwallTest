package com.example.jiwalltest.shared.errors;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void ressourceIntrouvableRetourne404() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/problems/99");

        ResponseEntity<ApiErrorResponse> response = handler.handleResourceNotFound(
                new ResourceNotFoundException("Problème introuvable."),
                request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(404, body.status());
        assertEquals("NOT_FOUND", body.code());
        assertEquals("Problème introuvable.", body.message());
        assertEquals("/api/problems/99", body.path());
        assertTrue(body.fieldErrors().isEmpty());
    }

    @Test
    void regleMetierNonRespecteeRetourne400() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/observations");

        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessRule(
                new BusinessRuleException("Le lot est obligatoire pour rattacher cette observation."),
                request
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("BUSINESS_RULE_VIOLATION", body.code());
        assertEquals(
                "Le lot est obligatoire pour rattacher cette observation.",
                body.message()
        );
    }

    @Test
    void authentificationEchoueeRetourne401AvecMessageGenerique() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        ResponseEntity<ApiErrorResponse> response = handler.handleAuthentication(
                new BadCredentialsException("Téléphone inconnu"),
                request
        );

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("UNAUTHENTICATED", body.code());
        assertEquals("Téléphone ou mot de passe incorrect.", body.message());
    }

    @Test
    void exceptionInattendueRetourne500SansDetailTechnique() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");

        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpected(
                new IllegalStateException("détail technique interne"),
                request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(500, body.status());
        assertEquals("INTERNAL_ERROR", body.code());
        assertEquals("Une erreur interne est survenue.", body.message());
        assertFalse(body.message().contains("détail technique interne"));
    }
}
