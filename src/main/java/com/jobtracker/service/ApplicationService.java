package com.jobtracker.service;

import com.jobtracker.dto.ApplicationRequest;
import com.jobtracker.dto.ApplicationResponse;
import com.jobtracker.dto.PageResponse;
import com.jobtracker.exception.ResourceNotFoundException;
import com.jobtracker.model.AppUser;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;
import com.jobtracker.repository.JobApplicationRepository;
import com.jobtracker.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/** Business logic. Every operation is scoped to the authenticated user. */
@Service
@Transactional
public class ApplicationService {

    private static final int MAX_PAGE_SIZE = 100;

    private final JobApplicationRepository applications;
    private final UserRepository users;

    public ApplicationService(JobApplicationRepository applications, UserRepository users) {
        this.applications = applications;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> list(String username, ApplicationStatus status, int page, int size) {
        AppUser owner = owner(username);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<JobApplication> result = (status == null)
                ? applications.findByOwner(owner, pageable)
                : applications.findByOwnerAndStatus(owner, status, pageable);
        return PageResponse.from(result.map(ApplicationResponse::from));
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(String username, Long id) {
        return ApplicationResponse.from(find(username, id));
    }

    public ApplicationResponse create(String username, ApplicationRequest request) {
        JobApplication application = new JobApplication(owner(username));
        apply(application, request);
        return ApplicationResponse.from(applications.save(application));
    }

    public ApplicationResponse update(String username, Long id, ApplicationRequest request) {
        JobApplication application = find(username, id);
        apply(application, request);
        return ApplicationResponse.from(application);
    }

    public void delete(String username, Long id) {
        applications.delete(find(username, id));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> stats(String username) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            counts.put(s.name(), 0L);
        }
        for (Object[] row : applications.countByStatus(owner(username))) {
            counts.put(((ApplicationStatus) row[0]).name(), (Long) row[1]);
        }
        return counts;
    }

    private AppUser owner(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private JobApplication find(String username, Long id) {
        return applications.findByIdAndOwner(id, owner(username))
                .orElseThrow(() -> new ResourceNotFoundException("Application " + id + " not found"));
    }

    private void apply(JobApplication target, ApplicationRequest r) {
        target.setCompany(r.company().trim());
        target.setRole(r.role().trim());
        target.setLocation(r.location());
        target.setJobUrl(r.jobUrl());
        target.setStatus(r.status());
        target.setAppliedDate(r.appliedDate());
        target.setNotes(r.notes());
    }
}
