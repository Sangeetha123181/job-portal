package com.careerspring.portal.service;

import com.careerspring.portal.dto.ApiDtos.JobRequest;
import com.careerspring.portal.dto.ApiDtos.JobResponse;
import com.careerspring.portal.exception.ApiException;
import com.careerspring.portal.model.AppUser;
import com.careerspring.portal.model.Job;
import com.careerspring.portal.model.JobStatus;
import com.careerspring.portal.repository.JobRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.careerspring.portal.model.EmploymentType;
import com.careerspring.portal.model.WorkMode;

@Service
public class JobService {
    private final JobRepository jobRepository;

    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> search(String query, String location, EmploymentType employmentType,
                                    WorkMode workMode, String category, BigDecimal minSalary,
                                    BigDecimal maxSalary, int page, int size) {
        if (minSalary != null && maxSalary != null && minSalary.compareTo(maxSalary) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimum salary cannot exceed maximum salary.");
        }
        Specification<Job> specification = (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("status"), JobStatus.PUBLISHED));
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern),
                        builder.like(builder.lower(root.get("companyName")), pattern),
                        builder.like(builder.lower(root.get("description")), pattern),
                        builder.like(builder.lower(root.get("category")), pattern)));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(builder.like(builder.lower(root.get("location")),
                        "%" + location.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (employmentType != null) {
                predicates.add(builder.equal(root.get("employmentType"), employmentType));
            }
            if (workMode != null) {
                predicates.add(builder.equal(root.get("workMode"), workMode));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(builder.equal(builder.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (minSalary != null) {
                predicates.add(builder.or(builder.isNull(root.get("maxSalary")),
                        builder.greaterThanOrEqualTo(root.get("maxSalary"), minSalary)));
            }
            if (maxSalary != null) {
                predicates.add(builder.or(builder.isNull(root.get("minSalary")),
                        builder.lessThanOrEqualTo(root.get("minSalary"), maxSalary)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return jobRepository.findAll(specification,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public JobResponse getPublicJob(Long id) {
        Job job = jobRepository.findById(id)
                .filter(item -> item.getStatus() == JobStatus.PUBLISHED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job not found."));
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getEmployerJobs(AppUser employer) {
        return jobRepository.findByCreatedBy_IdOrderByCreatedAtDesc(employer.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public JobResponse create(JobRequest request, AppUser employer) {
        validateSalaryRange(request.minSalary(), request.maxSalary());
        Job job = new Job(
                request.title().trim(), request.description().trim(), employer.getCompanyName(),
                request.location().trim(), request.employmentType(), request.workMode(),
                request.category().trim(), request.minSalary(), request.maxSalary(), employer);
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse update(Long id, JobRequest request, AppUser employer) {
        validateSalaryRange(request.minSalary(), request.maxSalary());
        Job job = ownedJob(id, employer);
        if (job.getStatus() == JobStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Closed jobs cannot be edited.");
        }
        job.update(request.title().trim(), request.description().trim(), request.location().trim(),
                request.employmentType(), request.workMode(), request.category().trim(),
                request.minSalary(), request.maxSalary());
        return toResponse(job);
    }

    @Transactional
    public void close(Long id, AppUser employer) {
        Job job = ownedJob(id, employer);
        job.close();
    }

    @Transactional(readOnly = true)
    public Job requirePublishedJob(Long id) {
        return jobRepository.findById(id)
                .filter(job -> job.getStatus() == JobStatus.PUBLISHED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "This job is no longer accepting applications."));
    }

    @Transactional(readOnly = true)
    public Job requireOwnedJob(Long id, AppUser employer) {
        return ownedJob(id, employer);
    }

    private Job ownedJob(Long id, AppUser employer) {
        return jobRepository.findByIdAndCreatedBy_Id(id, employer.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job not found."));
    }

    private void validateSalaryRange(BigDecimal minSalary, BigDecimal maxSalary) {
        if (minSalary != null && maxSalary != null && minSalary.compareTo(maxSalary) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimum salary cannot exceed maximum salary.");
        }
    }

    private JobResponse toResponse(Job job) {
        return new JobResponse(job.getId(), job.getTitle(), job.getDescription(), job.getCompanyName(),
                job.getLocation(), job.getEmploymentType(), job.getWorkMode(), job.getCategory(),
                job.getMinSalary(), job.getMaxSalary(), job.getStatus().name(),
                job.getCreatedAt(), job.getUpdatedAt());
    }
}
