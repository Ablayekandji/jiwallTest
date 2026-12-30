package com.example.jiwalltest.observation.controllers;

import com.example.jiwalltest.observation.dtos.CreateObservationRequest;
import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.services.ObservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/observations")
@RequiredArgsConstructor
public class ObservationController {

    private final ObservationService observationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationResponse create(@Valid @RequestBody CreateObservationRequest request) {
        return observationService.create(request);
    }
}
