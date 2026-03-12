package com.gridinsight.backend.LMDAM_4.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents a single hourly load reading for a given zone.
 * This is the historical data that the Forecast module queries
 * ("last 14 days of load data") to produce day-ahead forecasts.
 */
@Entity
@Table(name = "load_data")
public class LoadData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The grid zone this reading belongs to (e.g. "ZONE-A"). */
    @Column(nullable = false)
    private String zoneId;

    /** Timestamp of the reading (hourly granularity). */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Column(nullable = false)
    private LocalDateTime timestamp;

    /** The measured load value in MW. */
    @Column(nullable = false)
    private Double loadValueMw;

    public LoadData() {}

    public LoadData(String zoneId, LocalDateTime timestamp, Double loadValueMw) {
        this.zoneId = zoneId;
        this.timestamp = timestamp;
        this.loadValueMw = loadValueMw;
    }

    // --- Getters & Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getZoneId() { return zoneId; }
    public void setZoneId(String zoneId) { this.zoneId = zoneId; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Double getLoadValueMw() { return loadValueMw; }
    public void setLoadValueMw(Double loadValueMw) { this.loadValueMw = loadValueMw; }
}

