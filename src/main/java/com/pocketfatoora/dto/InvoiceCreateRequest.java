package com.pocketfatoora.dto;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class InvoiceCreateRequest {
    private Long egsUnitId;
    private String itemName;
    private BigDecimal quantity;
    private BigDecimal unitPriceExclVat;

    // Optional B2B buyer fields (required for Standard invoices 0100000)
    private String buyerName;
    private String buyerVatNumber;
    private String buyerCrn;
    private String buyerStreetName;
    private String buyerBuildingNumber;
    private String buyerDistrict;
    private String buyerCity;
    private String buyerPostalCode;

    // Optional for Credit/Debit notes
    private String reason;
    private String billingReferenceId;
}