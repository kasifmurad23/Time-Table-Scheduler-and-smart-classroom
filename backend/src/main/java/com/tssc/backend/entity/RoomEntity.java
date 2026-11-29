package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@Table(name = "rooms")
public class RoomEntity extends BaseEntity {
    public RoomEntity() {
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "institution_id", length = 36, columnDefinition = "CHAR(36)")
    private String institutionId;

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String v) {
        institutionId = v;
    }

    @Column(name = "name")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    @Column(name = "room_type")
    private String roomType;

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String v) {
        roomType = v;
    }

    @Column(name = "capacity")
    private Integer capacity;

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer v) {
        capacity = v;
    }

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "equipment_tags", columnDefinition = "json")
    private List<String> equipmentTags;

    public List<String> getEquipmentTags() {
        return equipmentTags;
    }

    public void setEquipmentTags(List<String> v) {
        equipmentTags = v;
    }
}


