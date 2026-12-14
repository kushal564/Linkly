package com.linkly.controller;

import com.linkly.dto.common.ApiResponse;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.dto.url.UrlResponse;
import com.linkly.service.UrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Tag(name = "Public Shortener", description = "Rate-limited public URL shortening for landing page quick demo")
public class PublicUrlController {

    private final UrlService urlService;

    @PostMapping("/shorten")
    @Operation(summary = "Create a temporary public short URL (7-day expiry)")
    public ResponseEntity<ApiResponse<UrlResponse>> shortenPublic(@Valid @RequestBody CreateUrlRequest request) {
        UrlResponse created = urlService.createPublicUrl(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Short URL created", created));
    }
}
