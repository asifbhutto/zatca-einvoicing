package com.pocketfatoora.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class ZatcaQrDecoderService {

    public Map<String, Object> decodeSupplierQr(String base64Qr) {
        if (base64Qr == null || base64Qr.trim().isEmpty()) {
            throw new IllegalArgumentException("QR Base64 string cannot be empty");
        }

        byte[] bytes = Base64.getDecoder().decode(base64Qr.trim());
        Map<Integer, byte[]> rawTags = new HashMap<>();

        int index = 0;
        while (index < bytes.length) {
            int tag = bytes[index++] & 0xFF;
            if (index >= bytes.length) {
                throw new IllegalArgumentException("Malformed TLV QR: missing length byte");
            }
            int length = bytes[index++] & 0xFF;
            if (index + length > bytes.length) {
                throw new IllegalArgumentException("Malformed TLV QR: invalid byte length for tag " + tag);
            }
            byte[] value = new byte[length];
            System.arraycopy(bytes, index, value, 0, length);
            rawTags.put(tag, value);
            index += length;
        }

        Map<String, Object> result = new HashMap<>();

        result.put("sellerName", utf8(rawTags.get(1)));
        String vatNumber = utf8(rawTags.get(2));
        result.put("vatNumber", vatNumber);
        result.put("isValidSaudiVat", vatNumber != null && vatNumber.matches("^3\\d{13}3$"));
        result.put("timestamp", utf8(rawTags.get(3)));
        result.put("invoiceTotalWithVat", utf8(rawTags.get(4)));
        result.put("vatAmount", utf8(rawTags.get(5)));

        // Tag 6: Invoice Hash (Base64 text)
        result.put("invoiceHash", utf8(rawTags.get(6)));

        // Tag 7: ECDSA Signature (Base64 text)
        result.put("signature", utf8(rawTags.get(7)));

        // Tag 8: ECDSA Public Key (raw DER bytes)
        byte[] publicKeyBytes = rawTags.get(8);
        result.put("publicKey", publicKeyBytes != null
                ? Base64.getEncoder().encodeToString(publicKeyBytes) : null);

        // Tag 9: ZATCA CA signature of public key (raw bytes, simplified invoices)
        byte[] certSigBytes = rawTags.get(9);
        result.put("certificateSignature", certSigBytes != null
                ? Base64.getEncoder().encodeToString(certSigBytes) : null);

        boolean phase2Complete = rawTags.containsKey(6)
                && rawTags.containsKey(7)
                && rawTags.containsKey(8);
        result.put("phase2Complete", phase2Complete);

        return result;
    }

    private String utf8(byte[] bytes) {
        return bytes != null ? new String(bytes, StandardCharsets.UTF_8) : null;
    }
}