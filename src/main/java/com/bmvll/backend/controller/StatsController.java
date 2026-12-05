package com.bmvll.backend.controller;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bmvll.backend.dto.StatsResponse;
import com.bmvll.backend.service.StatsService;

/** Indicadores del panel: requiere ADMIN/LIBRARIAN (ver SecurityConfig). */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping
    public StatsResponse get() {
        return statsService.getStats(Instant.now());
    }
}
