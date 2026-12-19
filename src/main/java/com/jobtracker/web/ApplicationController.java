package com.jobtracker.web;

import com.jobtracker.dto.ApplicationRequest;
import com.jobtracker.dto.ApplicationResponse;
import com.jobtracker.dto.PageResponse;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ApplicationResponse> list(Authentication auth,
                                                  @RequestParam(required = false) ApplicationStatus status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return service.list(auth.getName(), status, page, size);
    }

    @GetMapping("/stats")
    public Map<String, Long> stats(Authentication auth) {
        return service.stats(auth.getName());
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(Authentication auth, @PathVariable Long id) {
        return service.get(auth.getName(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse create(Authentication auth, @Valid @RequestBody ApplicationRequest request) {
        return service.create(auth.getName(), request);
    }

    @PutMapping("/{id}")
    public ApplicationResponse update(Authentication auth, @PathVariable Long id,
                                      @Valid @RequestBody ApplicationRequest request) {
        return service.update(auth.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) {
        service.delete(auth.getName(), id);
    }
}
