package com.bmvll.backend.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void keepsStatusAndReason() {
        ResponseEntity<Map<String, Object>> response = handler.handleStatus(
                new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un socio con ese documento"));

        assertEquals(409, response.getStatusCode().value());
        assertEquals("Ya existe un socio con ese documento", response.getBody().get("message"));
        assertEquals("Conflict", response.getBody().get("error"));
    }

    @Test
    void fallsBackToReasonPhraseWhenThereIsNoMessage() {
        ResponseEntity<Map<String, Object>> response = handler.handleStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND));

        assertEquals(404, response.getStatusCode().value());
        assertEquals("Not Found", response.getBody().get("message"));
    }
}
