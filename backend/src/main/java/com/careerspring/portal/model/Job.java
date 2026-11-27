package com.careerspring.portal.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "jobs")
public class Job {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(nullable = false, length = 10000)
    private String description;

    @Column(nullable = false, length = 120)
    private String companyName;

    @Column(nullable = false, length = 120)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WorkMode workMode;

    @Column(nullable = false, length = 60)
    private String category;

    @DecimalMin("0.0")
    @Column(precision = 12, scale = 2)
    private BigDecimal minSalary;

    @DecimalMin("0.0")
    @Column(precision = 12, scale = 2)
    private BigDecimal maxSalary;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employer_id", nullable = false)
    private AppUser createdBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private JobStatus status = JobStatus.PUBLISHED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Job() {
    }

    public Job(String title, String description, String companyName, String location,
               EmploymentType employmentType, WorkMode workMode, String category,
               BigDecimal minSalary, BigDecimal maxSalary, AppUser createdBy) {
        this.title = title;
        this.description = description;
        this.companyName = companyName;
        this.location = location;
        this.employmentType = employmentType;
        this.workMode = workMode;
        this.category = category;
        this.minSalary = minSalary;
        this.maxSalary = maxSalary;
        this.createdBy = createdBy;
        this.status = JobStatus.PUBLISHED;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void update(String title, String description, String location,
                       EmploymentType employmentType, WorkMode workMode, String category,
                       BigDecimal minSalary, BigDecimal maxSalary) {
        this.title = title;
        this.description = description;
        this.location = location;
        this.employmentType = employmentType;
        this.workMode = workMode;
        this.category = category;
        this.minSalary = minSalary;
        this.maxSalary = maxSalary;
    }

    public void close() {
        status = JobStatus.CLOSED;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCompanyName() { return companyName; }
    public String getLocation() { return location; }
    public EmploymentType getEmploymentType() { return employmentType; }
    public WorkMode getWorkMode() { return workMode; }
    public String getCategory() { return category; }
    public BigDecimal getMinSalary() { return minSalary; }
    public BigDecimal getMaxSalary() { return maxSalary; }
    public AppUser getCreatedBy() { return createdBy; }
    public JobStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
