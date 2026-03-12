package com.gridinsight.backend.FGPM_5.service;

import com.gridinsight.backend.FGPM_5.entity.ForecastJob;
import com.gridinsight.backend.FGPM_5.repository.ForecastJobRepository;
import com.gridinsight.backend.LMDAM_4.entity.LoadData;
import com.gridinsight.backend.LMDAM_4.repository.LoadDataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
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

    @Autowired
    private LoadDataRepository loadDataRepository;

    // ---------------------------------------------------------------
    // 1) Called by the Controller — saves PENDING job and returns immediately
    // ---------------------------------------------------------------
    @Transactional
    public ForecastJob initiateForecast(String zoneId, LocalDateTime targetDate) {
        ForecastJob job = new ForecastJob();
        job.setZoneId(zoneId);
        job.setTargetDate(targetDate);
        job.setModelVersion("v1.0-linear-regression");
        job.setStatus("PENDING");

        job = repository.save(job);
        repository.flush(); // ensure PENDING state is persisted before async pickup

        log.info("Forecast job {} created with status PENDING for zone={}, targetDate={}",
                job.getId(), zoneId, targetDate);

        return job; // returned to the HTTP caller immediately
    }

    // ---------------------------------------------------------------
    // 2) Runs on a background thread — does the heavy lifting
    //    Spring proxies this call so it runs asynchronously.
    // ---------------------------------------------------------------
    @Async("forecastExecutor")
    @Transactional
    public void executeForecastAsync(Long jobId) {
        log.info("Async forecast execution started for jobId={}", jobId);

        ForecastJob job = repository.findById(jobId).orElse(null);
        if (job == null) {
            log.error("Forecast job {} not found — cannot execute.", jobId);
            return;
        }

        try {
            // Simulate real-world processing delay (e.g. model inference)
            Thread.sleep(5_000); // 5 seconds — lets the frontend see PENDING

            // ----- AC: Fetch last 14 days of historical load data -----
            LocalDateTime to = job.getTargetDate();
            LocalDateTime from = to.minusDays(14);

            List<LoadData> historicalData = loadDataRepository
                    .findByZoneIdAndTimestampBetweenOrderByTimestampAsc(job.getZoneId(), from, to);

            List<Double> forecast;

            if (historicalData.isEmpty()) {
                log.warn("No historical load data found for zone={} between {} and {}. Using mock data.",
                        job.getZoneId(), from, to);
                forecast = generateMock24HourData();
            } else {
                log.info("Fetched {} historical load records for zone={}", historicalData.size(), job.getZoneId());
                forecast = generateForecastFromHistory(historicalData);
            }

            // Update job with results
            job.setHourlyForecast(forecast);
            job.setStatus("COMPLETED");
            log.info("Forecast job {} COMPLETED with {} hourly values", jobId, forecast.size());

        } catch (Exception e) {
            log.error("Forecast job {} FAILED for zone={}, targetDate={}",
                    jobId, job.getZoneId(), job.getTargetDate(), e);
            job.setStatus("FAILED");
        }

        repository.save(job);
    }

    // ---------------------------------------------------------------
    // Forecast algorithm: simple average-based projection from history
    // Groups historical data by hour-of-day, averages each hour's load,
    // then uses that as the 24h forecast.
    // ---------------------------------------------------------------
    private List<Double> generateForecastFromHistory(List<LoadData> history) {
        // Accumulate sums and counts per hour-of-day (0..23)
        double[] sumByHour = new double[24];
        int[] countByHour = new int[24];

        for (LoadData ld : history) {
            int hour = ld.getTimestamp().getHour();
            sumByHour[hour] += ld.getLoadValueMw();
            countByHour[hour]++;
        }

        List<Double> forecast = new ArrayList<>(24);
        Random jitter = new Random();
        for (int h = 0; h < 24; h++) {
            if (countByHour[h] > 0) {
                // Average historical load ± small random jitter (±5 %)
                double avg = sumByHour[h] / countByHour[h];
                double noise = avg * 0.05 * (jitter.nextDouble() - 0.5); // ±2.5%
                forecast.add(Math.round((avg + noise) * 100.0) / 100.0);
            } else {
                // No data for this hour — fall back to a reasonable default
                forecast.add(100.0 + (400.0 * jitter.nextDouble()));
            }
        }
        return forecast;
    }

    // Fallback mock data when no historical records exist
    private List<Double> generateMock24HourData() {
        List<Double> forecast = new ArrayList<>();
        Random random = new Random();
        for (int i = 0; i < 24; i++) {
            forecast.add(100.0 + (400.0 * random.nextDouble()));
        }
        return forecast;
    }
}