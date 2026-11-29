package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "scheduling_constraints")
public class SchedulingConstraintEntity extends BaseEntity {
    public SchedulingConstraintEntity() {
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

    @Column(name = "constraint_key")
    private String key;

    public String getKey() {
        return key;
    }

    public void setKey(String v) {
        key = v;
    }

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "constraint_value", columnDefinition = "json")
    private Map<String, Object> value;

    public Map<String, Object> getValue() {
        return value;
    }

    public void setValue(Map<String, Object> v) {
        value = v;
    }

    @Column(name = "kind")
    private String kind;

    public String getKind() {
        return kind;
    }

    public void setKind(String v) {
        kind = v;
    }
}



