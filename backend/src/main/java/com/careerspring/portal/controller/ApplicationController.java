package com.careerspring.portal.controller;

import com.careerspring.portal.dto.ApiDtos.ApplicationResponse;
import com.careerspring.portal.dto.ApiDtos.StatusRequest;
import com.careerspring.portal.model.AppUser;
import com.careerspring.portal.service.ApplicationService;
import com.careerspring.portal.service.ApplicationService.ResumeDownload;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ApplicationController {
    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/jobs/{jobId}/applications")
    public ApplicationResponse apply(
            @PathVariable Long jobId,
            @RequestParam("resume") MultipartFile resume,
            @RequestParam(required = false) String coverLetter,
            @AuthenticationPrincipal AppUser candidate) {
        return applicationService.apply(jobId, candidate, resume, coverLetter);
    }

    @GetMapping("/applications/mine")
    public List<ApplicationResponse> mine(@AuthenticationPrincipal AppUser candidate) {
        return applicationService.candidateApplications(candidate);
    }

    @GetMapping("/applications/{id}/resume")
    public ResponseEntity<Resource> candidateResume(@PathVariable Long id, @AuthenticationPrincipal AppUser candidate) {
        return resumeResponse(applicationService.resumeForCandidate(id, candidate));
    }

    @GetMapping("/employer/applications/{id}/resume")
    public ResponseEntity<Resource> employerResume(@PathVariable Long id, @AuthenticationPrincipal AppUser employer) {
        return resumeResponse(applicationService.resumeForEmployer(id, employer));
    }

    @PatchMapping("/employer/applications/{id}/status")
    public ApplicationResponse updateStatus(@PathVariable Long id, @Valid @org.springframework.web.bind.annotation.RequestBody StatusRequest request,
                                            @AuthenticationPrincipal AppUser employer) {
        return applicationService.updateStatus(id, request.status(), employer);
    }

    private ResponseEntity<Resource> resumeResponse(ResumeDownload download) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(download.filename(), StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(download.path()));
    }
}
