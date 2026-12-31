package com.pocketfatoora.dto;

import lombok.Data;

@Data
public class PlanStatusResponse {
    private Long egsUnitId;
    private String planType;
    private Integer monthlyInvoiceCount;
    private Integer monthlyLimit;
    private String planExpiryDate;
    private String quotaResetDate;
}