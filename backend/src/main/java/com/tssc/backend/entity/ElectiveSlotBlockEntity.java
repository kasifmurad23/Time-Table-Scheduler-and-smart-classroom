package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "elective_slot_blocks")
public class ElectiveSlotBlockEntity {
    @Id
    @Column(name = "time_slot_id", length = 36)
    private String timeSlotId;

    public ElectiveSlotBlockEntity() {
    }

    public ElectiveSlotBlockEntity(String id) {
        timeSlotId = id;
    }

    public String getTimeSlotId() {
        return timeSlotId;
    }
}
