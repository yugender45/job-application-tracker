package com.jobtracker.repository;

import com.jobtracker.model.AppUser;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    Page<JobApplication> findByOwner(AppUser owner, Pageable pageable);

    Page<JobApplication> findByOwnerAndStatus(AppUser owner, ApplicationStatus status, Pageable pageable);

    // Always look records up together with their owner so users can never read each other's data.
    Optional<JobApplication> findByIdAndOwner(Long id, AppUser owner);

    @Query("select a.status, count(a) from JobApplication a where a.owner = :owner group by a.status")
    List<Object[]> countByStatus(@Param("owner") AppUser owner);
}
