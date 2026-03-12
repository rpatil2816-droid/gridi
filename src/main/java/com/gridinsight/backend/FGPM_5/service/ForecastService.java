package com.gridinsight.backend.FGPM_5.service;

import com.gridinsight.backend.FGPM_5.entity.ForecastJob;
import com.gridinsight.backend.FGPM_5.repository.ForecastJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class ForecastService {

    private static final Logger log = LoggerFactory.getLogger(ForecastService.class);

    @Autowired
    private ForecastJobRepository repository;

    @Transactional
    public ForecastJob runDayAheadForecast(String zoneId, LocalDateTime targetDate) {
        // 1. Initialize the Job
        ForecastJob job = new ForecastJob();
        job.setZoneId(zoneId);
        job.setTargetDate(targetDate);
        job.setModelVersion("v1.0-linear-regression"); // Storing model version per AC
        job.setStatus("PENDING");

        // Save initial pending status
        job = repository.save(job);
        repository.flush(); // ensure PENDING state is persisted

        try {
            // 2. Simulate fetching the last 14 days of load data (Input Requirement)
            // In a real scenario, you would query your Load Monitoring tables here.

            // 3. Simulate generating a 24-hour forecast (Output Requirement)
            List<Double> simulatedForecast = generateMock24HourData();

            // 4. Update the job with results
            job.setHourlyForecast(simulatedForecast);
            job.setStatus("COMPLETED");

        } catch (Exception e) {
            log.error("Forecast job failed for zone={}, targetDate={}", zoneId, targetDate, e);
            job.setStatus("FAILED");
        }

        // Save and return the updated job
        return repository.save(job);
    }

    // Helper method to generate dummy data for the beginner implementation
    private List<Double> generateMock24HourData() {
        List<Double> forecast = new ArrayList<>();
        Random random = new Random();
        for (int i = 0; i < 24; i++) {
            // Generates a mock load value between 100.0 and 500.0 MW
            forecast.add(100.0 + (400.0 * random.nextDouble()));
        }
        return forecast;
    }
}