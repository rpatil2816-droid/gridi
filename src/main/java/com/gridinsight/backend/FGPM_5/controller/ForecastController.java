package com.gridinsight.backend.FGPM_5.controller;

import com.gridinsight.backend.FGPM_5.dto.ForecastRequest;
import com.gridinsight.backend.FGPM_5.entity.ForecastJob;
import com.gridinsight.backend.FGPM_5.service.ForecastService;
import com.gridinsight.backend.FGPM_5.repository.ForecastJobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/forecast")
public class ForecastController {

    @Autowired
    private ForecastService forecastService;

    @Autowired
    private ForecastJobRepository repository;

    /**
     * POST /api/v1/forecast/run
     *
     * Triggers a day-ahead load forecast asynchronously.
     * Returns the job immediately with status = PENDING (HTTP 202 Accepted).
     * The actual computation runs in a background thread.
     * The frontend should poll GET /job/{id} to track progress.
     */
    @PreAuthorize("hasAnyRole('PLANNER','ADMIN')")
    @PostMapping("/run")
    public ResponseEntity<?> runForecast(@RequestBody ForecastRequest request) {
        if (request.getZoneId() == null || request.getZoneId().isBlank()) {
            return ResponseEntity.badRequest().body("zoneId is required");
        }
        if (request.getTargetDate() == null) {
            return ResponseEntity.badRequest()
                    .body("targetDate is required. Expected format: yyyy-MM-dd'T'HH:mm:ss (e.g. 2026-03-12T00:00:00)");
        }

        // Step 1: Save job as PENDING and return immediately
        ForecastJob pendingJob = forecastService.initiateForecast(
                request.getZoneId(), request.getTargetDate());

        // Step 2: Kick off the async background computation
        forecastService.executeForecastAsync(pendingJob.getId());

        // Return 202 Accepted with the PENDING job so the client can poll /job/{id}
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(pendingJob);
    }

    /**
     * GET /api/v1/forecast/job/{id}
     *
     * Returns the current state of a forecast job.
     * The frontend polls this to see when status changes from PENDING → COMPLETED / FAILED.
     */
    @PreAuthorize("hasAnyRole('PLANNER','ADMIN')")
    @GetMapping("/job/{id}")
    public ResponseEntity<ForecastJob> getJobStatus(@PathVariable Long id) {
        Optional<ForecastJob> job = repository.findById(id);
        return job.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}