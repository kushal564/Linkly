package com.linkly.controller;

import com.linkly.entity.ShortUrl;
import com.linkly.security.SecurityUtils;
import com.linkly.service.QrCodeService;
import com.linkly.service.UrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/urls")
@RequiredArgsConstructor
@Tag(name = "QR Code", description = "Generate and download PNG QR codes for shortened URLs")
public class QrCodeController {

    private final UrlService urlService;
    private final QrCodeService qrCodeService;

    @GetMapping(value = "/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Generate PNG QR code for a shortened URL")
    public ResponseEntity<byte[]> getQrCode(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "320") int size,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        ShortUrl shortUrl = urlService.findOwnedOrAdminUrl(SecurityUtils.requireCurrentUserId(), id);
        byte[] pngBytes = qrCodeService.generateQrCodeForShortCode(shortUrl.getShortCode(), size);

        ContentDisposition disposition = download
                ? ContentDisposition.attachment().filename("linkly-" + shortUrl.getShortCode() + ".png").build()
                : ContentDisposition.inline().filename("linkly-" + shortUrl.getShortCode() + ".png").build();

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pngBytes);
    }
}
