package com.linkly.controller;

import com.linkly.config.AppProperties;
import com.linkly.dto.common.ApiResponse;
import com.linkly.exception.LinkDisabledException;
import com.linkly.exception.LinkExpiredException;
import com.linkly.exception.ResourceNotFoundException;
import com.linkly.redirect.RedirectErrorPageRenderer;
import com.linkly.service.RedirectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequiredArgsConstructor
@Tag(name = "Redirection", description = "Public short code resolution and HTTP 302 redirection")
public class RedirectController {

    private final RedirectService redirectService;
    private final RedirectErrorPageRenderer errorPageRenderer;
    private final AppProperties appProperties;

    @GetMapping("/{shortCode:[a-zA-Z0-9_-]{3,32}}")
    @Operation(summary = "Resolve a short code and redirect to the original URL (HTTP 302)")
    public ResponseEntity<?> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        try {
            String targetUrl = redirectService.resolveRedirectTarget(shortCode, request);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(targetUrl))
                    .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate")
                    .build();
        } catch (ResourceNotFoundException ex) {
            return buildErrorResponse(request, HttpStatus.NOT_FOUND, "Link Not Found", ex.getMessage());
        } catch (LinkExpiredException ex) {
            return buildErrorResponse(request, HttpStatus.GONE, "Link Expired", ex.getMessage());
        } catch (LinkDisabledException ex) {
            return buildErrorResponse(request, HttpStatus.GONE, "Link Disabled", ex.getMessage());
        }
    }

    private ResponseEntity<?> buildErrorResponse(
            HttpServletRequest request,
            HttpStatus status,
            String title,
            String message
    ) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        boolean wantsHtml = accept != null && accept.contains(MediaType.TEXT_HTML_VALUE)
                && !accept.contains(MediaType.APPLICATION_JSON_VALUE);

        if (wantsHtml) {
            String html = errorPageRenderer.renderErrorPage(
                    status.value(),
                    title,
                    message,
                    appProperties.getFrontendUrl()
            );
            return ResponseEntity.status(status)
                    .contentType(MediaType.TEXT_HTML)
                    .body(html);
        }

        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.error(message));
    }
}
