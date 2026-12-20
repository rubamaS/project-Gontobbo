package com.buildnext.gontobbo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "final_results")
public class FinalResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long studentId;

    @Column(nullable = false)
    private int roleId;

    @Column(nullable = false)
    private int overallPercent;

    @Column(nullable = false)
    private boolean passed;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public FinalResult() {
    }

    public FinalResult(Long studentId, int roleId, int overallPercent, boolean passed) {
        this.studentId = studentId;
        this.roleId = roleId;
        this.overallPercent = overallPercent;
        this.passed = passed;
    }

    public Long getId() {
        return id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public int getRoleId() {
        return roleId;
    }

    public int getOverallPercent() {
        return overallPercent;
    }

    public boolean isPassed() {
        return passed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
