package com.pocketfatoora.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.stereotype.Service;

@Service
public class ZatcaQrEncoderService {

    /**
     * Encodes Phase 2 QR code with 9 TLV tags.
     * Tags 1-7: UTF-8 text.
     * Tags 8-9: raw bytes (decoded from Base64 input).
     */
    public String encodePhase2Qr(
            String sellerName,
            String vatNumber,
            String timestamp,
            String totalWithVat,
            String vatAmount,
            String invoiceHash,
            String signature,
            String publicKeyBase64,
            String certificateSignatureBase64
    ) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writeTag(out, 1, sellerName.getBytes(StandardCharsets.UTF_8));
        writeTag(out, 2, vatNumber.getBytes(StandardCharsets.UTF_8));
        writeTag(out, 3, timestamp.getBytes(StandardCharsets.UTF_8));
        writeTag(out, 4, totalWithVat.getBytes(StandardCharsets.UTF_8));
        writeTag(out, 5, vatAmount.getBytes(StandardCharsets.UTF_8));
        writeTag(out, 6, invoiceHash.getBytes(StandardCharsets.UTF_8));
        writeTag(out, 7, signature.getBytes(StandardCharsets.UTF_8));

        // Tag 8: Public Key (raw DER bytes)
        byte[] pubKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
        writeTag(out, 8, pubKeyBytes);

        // Tag 9: Certificate Signature (raw bytes, simplified invoices only)
        byte[] certSigBytes = Base64.getDecoder().decode(certificateSignatureBase64);
        writeTag(out, 9, certSigBytes);

        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    private void writeTag(ByteArrayOutputStream out, int tag, byte[] value) {
        out.write(tag & 0xFF);
        out.write(value.length & 0xFF);
        out.write(value, 0, value.length);
    }
}