package com.linkly.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.linkly.url.PublicUrlBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QrCodeService {

    private final PublicUrlBuilder publicUrlBuilder;

    public byte[] generateQrCodeForShortCode(String shortCode, int size) {
        String shortUrl = publicUrlBuilder.buildShortUrl(shortCode);
        return generatePngQrCode(shortUrl, size);
    }

    public byte[] generatePngQrCode(String content, int size) {
        int clampedSize = Math.min(Math.max(size, 128), 1024);
        QRCodeWriter writer = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = Map.of(
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN, 2
        );
        try {
            BitMatrix bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, clampedSize, clampedSize, hints);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
            return outputStream.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Failed to generate QR code", ex);
        }
    }
}
