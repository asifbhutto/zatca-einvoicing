package com.pocketfatoora.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import javax.persistence.*;

import lombok.Data;

@Entity
@Table(name = "invoice_records")
@Data
public class InvoiceRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long egsUnitId;
    private String invoiceNumber;

    @Column(nullable = false, unique = true)
    private String uuid;

    private Long icv;
    private String invoiceHash;

    private String itemName;

    @Column(precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 12, scale = 2)
    private BigDecimal vatAmount;

    @Column(precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(columnDefinition = "text")
    private String signedXml;

    @Column(columnDefinition = "text")
    private String qrCodeBase64;

    private String zatcaStatus;
    private LocalDateTime issuedAt = LocalDateTime.now();
}