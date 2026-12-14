package com.linkly.controller;

import com.linkly.dto.common.ApiResponse;
import com.linkly.dto.common.PageResponse;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.dto.url.UpdateUrlRequest;
import com.linkly.dto.url.UpdateUrlStatusRequest;
import com.linkly.dto.url.UrlResponse;
import com.linkly.security.SecurityUtils;
import com.linkly.service.UrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/urls")
@RequiredArgsConstructor
@Tag(name = "URL Management", description = "Create, search, update, toggle, and delete shortened URLs")
public class UrlController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "clickCount", "shortCode", "expiresAt");

    private final UrlService urlService;

    @PostMapping
    @Operation(summary = "Create a new shortened URL")
    public ResponseEntity<ApiResponse<UrlResponse>> createUrl(@Valid @RequestBody CreateUrlRequest request) {
        UrlResponse created = urlService.createUrl(SecurityUtils.requireCurrentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Short URL created", created));
    }

    @GetMapping
    @Operation(summary = "List, search, and filter current user's shortened URLs")
    public ResponseEntity<ApiResponse<PageResponse<UrlResponse>>> getUserUrls(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(direction, safeSort));

        PageResponse<UrlResponse> result = urlService.getUserUrls(
                SecurityUtils.requireCurrentUserId(),
                search,
                status,
                pageable
        );
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get details of a shortened URL")
    public ResponseEntity<ApiResponse<UrlResponse>> getUrl(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(urlService.getUrlById(SecurityUtils.requireCurrentUserId(), id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a shortened URL's target or metadata")
    public ResponseEntity<ApiResponse<UrlResponse>> updateUrl(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUrlRequest request
    ) {
        UrlResponse updated = urlService.updateUrl(SecurityUtils.requireCurrentUserId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Short URL updated", updated));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a shortened URL")
    public ResponseEntity<ApiResponse<UrlResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUrlStatusRequest request
    ) {
        UrlResponse updated = urlService.updateUrlStatus(
                SecurityUtils.requireCurrentUserId(),
                id,
                Boolean.TRUE.equals(request.active())
        );
        return ResponseEntity.ok(ApiResponse.ok("Short URL status updated", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a shortened URL")
    public ResponseEntity<ApiResponse<Void>> deleteUrl(@PathVariable UUID id) {
        urlService.deleteUrl(SecurityUtils.requireCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Short URL deleted", null));
    }
}
