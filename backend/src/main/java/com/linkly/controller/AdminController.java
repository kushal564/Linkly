package com.linkly.controller;

import com.linkly.dto.admin.AdminOverviewResponse;
import com.linkly.dto.common.ApiResponse;
import com.linkly.dto.common.PageResponse;
import com.linkly.dto.url.UrlResponse;
import com.linkly.dto.user.UserDto;
import com.linkly.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Administration", description = "Platform-wide user, URL moderation, and usage monitoring endpoints")
public class AdminController {

    private static final Set<String> USER_SORT_FIELDS = Set.of("createdAt", "name", "email", "role");
    private static final Set<String> URL_SORT_FIELDS = Set.of("createdAt", "clickCount", "shortCode", "expiresAt");

    private final AdminService adminService;

    @GetMapping("/overview")
    @Operation(summary = "Get platform-wide administration statistics")
    public ResponseEntity<ApiResponse<AdminOverviewResponse>> getOverview() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getPlatformOverview()));
    }

    @GetMapping("/users")
    @Operation(summary = "List all registered users")
    public ResponseEntity<ApiResponse<PageResponse<UserDto>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        String safeSort = USER_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(direction, safeSort));
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(search, pageable)));
    }

    @GetMapping("/urls")
    @Operation(summary = "List all shortened URLs across the platform")
    public ResponseEntity<ApiResponse<PageResponse<UrlResponse>>> listUrls(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        String safeSort = URL_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(direction, safeSort));
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAllUrls(search, status, pageable)));
    }

    @PatchMapping("/urls/{id}/disable")
    @Operation(summary = "Disable a suspicious or policy-violating short URL")
    public ResponseEntity<ApiResponse<UrlResponse>> disableUrl(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("URL disabled", adminService.disableUrl(id)));
    }

    @PatchMapping("/urls/{id}/enable")
    @Operation(summary = "Re-enable a disabled short URL")
    public ResponseEntity<ApiResponse<UrlResponse>> enableUrl(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("URL enabled", adminService.enableUrl(id)));
    }

    @DeleteMapping("/urls/{id}")
    @Operation(summary = "Delete an inappropriate short URL")
    public ResponseEntity<ApiResponse<Void>> deleteUrl(@PathVariable UUID id) {
        adminService.deleteUrl(id);
        return ResponseEntity.ok(ApiResponse.ok("URL deleted", null));
    }
}
