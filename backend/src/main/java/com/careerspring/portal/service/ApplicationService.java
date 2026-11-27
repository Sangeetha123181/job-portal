package com.careerspring.portal.service;

import com.careerspring.portal.dto.ApiDtos.ApplicationResponse;
import com.careerspring.portal.exception.ApiException;
import com.careerspring.portal.model.AppUser;
import com.careerspring.portal.model.ApplicationStatus;
import com.careerspring.portal.model.Job;
import com.careerspring.portal.model.JobApplication;
import com.careerspring.portal.repository.ApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;

@Service
public class ApplicationService {
    private final ApplicationRepository applicationRepository;
    private final JobService jobService;
    private final ResumeStorageService resumeStorageService;

    public ApplicationService(ApplicationRepository applicationRepository, JobService jobService,
                              ResumeStorageService resumeStorageService) {
        this.applicationRepository = applicationRepository;
        this.jobService = jobService;
        this.resumeStorageService = resumeStorageService;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, AppUser candidate, MultipartFile resume, String coverLetter) {
        Job job = jobService.requirePublishedJob(jobId);
        if (applicationRepository.existsByCandidate_IdAndJob_Id(candidate.getId(), jobId)) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already applied to this job.");
        }
        if (coverLetter != null && coverLetter.length() > 2000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cover letter must be 2,000 characters or fewer.");
        }
        String storedResume = resumeStorageService.storePdf(resume);
        try {
            JobApplication application = applicationRepository.save(new JobApplication(
                    candidate, job, storedResume, coverLetter == null ? null : coverLetter.trim()));
            return toResponse(application);
        } catch (RuntimeException exception) {
            resumeStorageService.delete(storedResume);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> candidateApplications(AppUser candidate) {
        return applicationRepository.findByCandidate_IdOrderByCreatedAtDesc(candidate.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> jobApplicants(Long jobId, AppUser employer) {
        jobService.requireOwnedJob(jobId, employer);
        return applicationRepository.findByJob_IdAndJob_CreatedBy_IdOrderByCreatedAtDesc(jobId, employer.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatus status, AppUser employer) {
        if (status == ApplicationStatus.APPLIED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "An employer cannot reset an application to APPLIED.");
        }
        JobApplication application = applicationRepository.findByIdAndJob_CreatedBy_Id(applicationId, employer.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found."));
        application.updateStatus(status);
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public ResumeDownload resumeForCandidate(Long applicationId, AppUser candidate) {
        JobApplication application = applicationRepository.findByIdAndCandidate_Id(applicationId, candidate.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found."));
        return download(application);
    }

    @Transactional(readOnly = true)
    public ResumeDownload resumeForEmployer(Long applicationId, AppUser employer) {
        JobApplication application = applicationRepository.findByIdAndJob_CreatedBy_Id(applicationId, employer.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found."));
        return download(application);
    }

    private ResumeDownload download(JobApplication application) {
        Path path = resumeStorageService.locate(application.getResumeStorageName());
        String safeName = "resume-" + application.getCandidate().getId() + ".pdf";
        return new ResumeDownload(path, safeName);
    }

    private ApplicationResponse toResponse(JobApplication application) {
        return new ApplicationResponse(application.getId(), application.getJob().getId(),
                application.getJob().getTitle(), application.getJob().getCompanyName(),
                application.getCandidate().getId(), application.getCandidate().getFullName(),
                application.getCandidate().getEmail(), application.getCoverLetter(),
                application.getStatus(), application.getCreatedAt());
    }

    public record ResumeDownload(Path path, String filename) {
    }
}
