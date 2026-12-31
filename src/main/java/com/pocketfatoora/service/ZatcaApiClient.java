package com.pocketfatoora.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class ZatcaApiClient {

    @Value("${zatca.environment:simulation}")
    private String environment;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String resolveGatewayUrl() {
        String base = "https://gw-fatoora.zatca.gov.sa/e-invoicing/";
        if ("simulation".equalsIgnoreCase(environment)) {
            return base + "simulation";
        } else if ("production".equalsIgnoreCase(environment)) {
            return base + "core";
        }
        return base + "developer-portal";
    }

    public Map<String, Object> requestComplianceCsid(String base64Csr, String otp) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("Accept-Version", "V2");
        headers.set("Accept-Language", "en");
        headers.set("OTP", otp);

        Map<String, String> body = new HashMap<>();
        body.put("csr", base64Csr);

        return executePost("/compliance", headers, body);
    }

    public Map<String, Object> submitComplianceInvoice(String binarySecurityToken, String secret,
                                                       String invoiceHash, String uuid, String base64SignedXml) {
        HttpHeaders headers = createBasicAuthHeaders(binarySecurityToken, secret);

        Map<String, String> body = new HashMap<>();
        body.put("invoiceHash", invoiceHash);
        body.put("uuid", uuid);
        body.put("invoice", base64SignedXml);

        return executePost("/compliance/invoices", headers, body);
    }

    public Map<String, Object> requestProductionCsid(String binarySecurityToken, String secret, long requestId) {
        HttpHeaders headers = createBasicAuthHeaders(binarySecurityToken, secret);

        Map<String, Object> body = new HashMap<>();
        body.put("compliance_request_id", requestId);

        return executePost("/production/csids", headers, body);
    }

    public Map<String, Object> reportSimplifiedInvoice(String prodToken, String prodSecret,
                                                       String invoiceHash, String uuid, String base64SignedXml) {
        HttpHeaders headers = createBasicAuthHeaders(prodToken, prodSecret);
        headers.set("Clearance-Status", "0");

        Map<String, String> body = new HashMap<>();
        body.put("invoiceHash", invoiceHash);
        body.put("uuid", uuid);
        body.put("invoice", base64SignedXml);

        return executePost("/invoices/reporting/single", headers, body);
    }

    private HttpHeaders createBasicAuthHeaders(String token, String secret) {
        String rawAuth = token + ":" + secret;
        String encodedAuth = Base64.getEncoder().encodeToString(rawAuth.getBytes(StandardCharsets.UTF_8));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("Accept-Version", "V2");
        headers.set("Accept-Language", "en");
        headers.set("Authorization", "Basic " + encodedAuth);
        return headers;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> executePost(String path, HttpHeaders headers, Object body) {
        String targetUrl = resolveGatewayUrl() + path;
        HttpEntity<Object> entity = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    targetUrl, HttpMethod.POST, entity, String.class
            );
            String responseBody = response.getBody();
            if (responseBody == null || !responseBody.trim().startsWith("{")) {
                throw new RuntimeException("Non-JSON response from [" + targetUrl + "]: " + responseBody);
            }
            return objectMapper.readValue(responseBody, Map.class);
        } catch (HttpClientErrorException ex) {
            throw new RuntimeException("ZATCA API Error [" + ex.getStatusCode() + "] at " + targetUrl
                    + ": " + ex.getResponseBodyAsString(), ex);
        } catch (Exception ex) {
            throw new RuntimeException("Failed calling ZATCA at " + targetUrl + ": " + ex.getMessage(), ex);
        }
    }
}