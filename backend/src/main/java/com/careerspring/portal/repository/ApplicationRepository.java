package com.careerspring.portal.repository;

import com.careerspring.portal.model.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<JobApplication, Long> {
    boolean existsByCandidate_IdAndJob_Id(Long candidateId, Long jobId);
    List<JobApplication> findByCandidate_IdOrderByCreatedAtDesc(Long candidateId);
    List<JobApplication> findByJob_IdAndJob_CreatedBy_IdOrderByCreatedAtDesc(Long jobId, Long employerId);
    Optional<JobApplication> findByIdAndJob_CreatedBy_Id(Long id, Long employerId);
    Optional<JobApplication> findByIdAndCandidate_Id(Long id, Long candidateId);
}
