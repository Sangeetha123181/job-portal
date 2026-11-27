package com.careerspring.portal.repository;

import com.careerspring.portal.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {
    Optional<Job> findByIdAndCreatedBy_Id(Long id, Long employerId);
    List<Job> findByCreatedBy_IdOrderByCreatedAtDesc(Long employerId);
}
