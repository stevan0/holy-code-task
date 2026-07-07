package org.stevan.holycodetask.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;
import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;
import org.stevan.holycodetask.service.ReleaseService;

import java.net.URI;
import java.util.List;


@RestController
@RequestMapping("/api/releases")
@Tag(name = "Releases", description = "Create, read, update and delete software releases")
public class ReleaseController {

    private final ReleaseService service;

    public ReleaseController(ReleaseService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List releases", description = "Returns all releases, optionally filtered by status and/or name.")
    public List<Release> list(
            @Parameter(description = "Filter by exact status")
            @RequestParam(required = false) Status status,
            @Parameter(description = "Filter by case-insensitive name fragment")
            @RequestParam(required = false) String name) {
        return service.list(status, name);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a release by id")
    public Release getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    @Operation(summary = "Create a release")
    public ResponseEntity<Release> create(@Valid @RequestBody ReleaseRequest request,
                                          UriComponentsBuilder uriBuilder) {
        Release created = service.create(request);
        URI location = uriBuilder.path("/api/releases/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing release")
    public Release update(@PathVariable Long id, @Valid @RequestBody ReleaseRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a release by id")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
