package com.gridinsight.backend.LMDAM_4.config;

import com.gridinsight.backend.LMDAM_4.entity.LoadData;
import com.gridinsight.backend.LMDAM_4.repository.LoadDataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Seeds the load_data table with 14 days of hourly readings (336 rows per zone)
 * so that the Forecast module has real historical input to work with.
 *
 * Runs only when the table is empty (first startup).
 */
@Configuration
public class LoadDataSeeder {

    private static final Logger log = LoggerFactory.getLogger(LoadDataSeeder.class);

    @Bean
    CommandLineRunner seedLoadData(LoadDataRepository repo) {
        return args -> {
            if (repo.count() > 0) {
                log.info("load_data table already populated — skipping seed.");
                return;
            }

            log.info("Seeding 14 days of hourly load data...");

            String[] zones = {"ZONE-A", "ZONE-B", "ZONE-C"};
            Random random = new Random(42); // fixed seed for reproducibility

            // Start 14 days before today at midnight
            LocalDateTime start = LocalDateTime.now().minusDays(14).withHour(0).withMinute(0).withSecond(0).withNano(0);

            List<LoadData> batch = new ArrayList<>();

            for (String zone : zones) {
                // Base load differs per zone
                double baseLoad = switch (zone) {
                    case "ZONE-A" -> 250.0;
                    case "ZONE-B" -> 180.0;
                    case "ZONE-C" -> 320.0;
                    default -> 200.0;
                };

                for (int day = 0; day < 14; day++) {
                    for (int hour = 0; hour < 24; hour++) {
                        LocalDateTime ts = start.plusDays(day).plusHours(hour);

                        // Realistic daily load curve: lower at night, peak mid-day
                        double hourFactor = getHourlyLoadFactor(hour);
                        double noise = (random.nextDouble() - 0.5) * 30; // ±15 MW jitter
                        double value = Math.round((baseLoad * hourFactor + noise) * 100.0) / 100.0;

                        batch.add(new LoadData(zone, ts, value));
                    }
                }
            }

            repo.saveAll(batch);
            log.info("Seeded {} load_data rows for {} zones.", batch.size(), zones.length);
        };
    }

    /**
     * Returns a multiplier (0.5 – 1.4) that simulates a realistic daily load shape:
     *   - Low overnight  (00:00-05:00)  ~0.5-0.6
     *   - Morning ramp   (06:00-09:00)  ~0.8-1.1
     *   - Daytime peak   (10:00-17:00)  ~1.2-1.4
     *   - Evening decline (18:00-23:00)  ~0.7-1.0
     */
    private static double getHourlyLoadFactor(int hour) {
        return switch (hour) {
            case 0, 1, 2, 3 -> 0.50;
            case 4           -> 0.55;
            case 5           -> 0.60;
            case 6           -> 0.75;
            case 7           -> 0.90;
            case 8           -> 1.05;
            case 9           -> 1.15;
            case 10          -> 1.25;
            case 11          -> 1.35;
            case 12          -> 1.40;
            case 13          -> 1.38;
            case 14          -> 1.35;
            case 15          -> 1.30;
            case 16          -> 1.25;
            case 17          -> 1.15;
            case 18          -> 1.00;
            case 19          -> 0.90;
            case 20          -> 0.80;
            case 21          -> 0.70;
            case 22          -> 0.60;
            case 23          -> 0.55;
            default          -> 1.00;
        };
    }
}

