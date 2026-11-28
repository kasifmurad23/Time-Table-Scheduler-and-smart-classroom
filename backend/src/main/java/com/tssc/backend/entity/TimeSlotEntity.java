package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalTime;

@Entity
@Table(name = "time_slots")
public class TimeSlotEntity extends BaseEntity {
    @Column(name = "institution_id", nullable = false)
    private String institutionId;
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;
    @Column(nullable = false)
    private Integer period;
    @Column(name = "starts_at", nullable = false)
    private LocalTime startsAt;
    @Column(name = "ends_at", nullable = false)
    private LocalTime endsAt;

    public TimeSlotEntity() {
    }

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String v) {
        institutionId = v;
    }

    public Integer getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(Integer v) {
        dayOfWeek = v;
    }

    public Integer getPeriod() {
        return period;
    }

    public void setPeriod(Integer v) {
        period = v;
    }

    public LocalTime getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(LocalTime v) {
        startsAt = v;
    }

    public LocalTime getEndsAt() {
        return endsAt;
    }

    public void setEndsAt(LocalTime v) {
        endsAt = v;
    }
}
