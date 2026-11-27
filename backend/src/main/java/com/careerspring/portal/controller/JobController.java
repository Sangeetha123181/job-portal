package com.careerspring.portal.controller;

import com.careerspring.portal.dto.ApiDtos.ApplicationResponse;
import com.careerspring.portal.dto.ApiDtos.JobRequest;
import com.careerspring.portal.dto.ApiDtos.JobResponse;
import com.careerspring.portal.model.AppUser;
import com.careerspring.portal.model.EmploymentType;
import com.careerspring.portal.model.WorkMode;
import com.careerspring.portal.service.ApplicationService;
import com.careerspring.portal.service.JobService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobService jobService;
    private final ApplicationService applicationService;

    public JobController(JobService jobService, ApplicationService applicationService) {
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    @GetMapping
    public Page<JobResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minSalary,
            @RequestParam(required = false) BigDecimal maxSalary,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return jobService.search(q, location, employmentType, workMode, category, minSalary, maxSalary, page, size);
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable Long id) {
        return jobService.getPublicJob(id);
    }

    @GetMapping("/mine")
    public List<JobResponse> mine(@AuthenticationPrincipal AppUser employer) {
        return jobService.getEmployerJobs(employer);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@Valid @RequestBody JobRequest request, @AuthenticationPrincipal AppUser employer) {
        return jobService.create(request, employer);
    }

    @PutMapping("/{id}")
    public JobResponse update(@PathVariable Long id, @Valid @RequestBody JobRequest request,
                              @AuthenticationPrincipal AppUser employer) {
        return jobService.update(id, request, employer);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(@PathVariable Long id, @AuthenticationPrincipal AppUser employer) {
        jobService.close(id, employer);
    }

    @GetMapping("/{id}/applications")
    public List<ApplicationResponse> applicants(@PathVariable Long id, @AuthenticationPrincipal AppUser employer) {
        return applicationService.jobApplicants(id, employer);
    }
}
