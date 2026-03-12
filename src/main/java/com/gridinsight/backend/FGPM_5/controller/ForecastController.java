package com.gridinsight.backend.FGPM_5.controller;

import com.gridinsight.backend.FGPM_5.dto.ForecastRequest;
import com.gridinsight.backend.FGPM_5.entity.ForecastJob;
import com.gridinsight.backend.FGPM_5.service.ForecastService;
import com.gridinsight.backend.FGPM_5.repository.ForecastJobRepository;
import org.springframework.beans.factory.annotation.Autowired;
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

    // Endpoint to trigger the forecast — only PLANNER (or ADMIN) can run
    @PreAuthorize("hasAnyRole('PLANNER','ADMIN')")
    @PostMapping("/run")
    public ResponseEntity<ForecastJob> runForecast(@RequestBody ForecastRequest request) {
        ForecastJob job = forecastService.runDayAheadForecast(request.getZoneId(), request.getTargetDate());
        return ResponseEntity.ok(job);
    }

    // Endpoint to make the Job Status visible (Per AC)
    @PreAuthorize("hasAnyRole('PLANNER','ADMIN')")
    @GetMapping("/job/{id}")
    public ResponseEntity<ForecastJob> getJobStatus(@PathVariable Long id) {
        Optional<ForecastJob> job = repository.findById(id);
        return job.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}