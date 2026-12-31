package com.pocketfatoora.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import javax.persistence.*;
import lombok.Data;

@Entity
@Table(name = "supplier_receipts")
@Data
public class SupplierReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long egsUnitId;

    @Column(nullable = false)
    private String sellerName;

    @Column(nullable = false, length = 15)
    private String sellerVatNumber;

    @Column(nullable = false)
    private boolean validSaudiVat;

    private String receiptTimestamp;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalWithVat;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal vatAmount;

    @Column(nullable = false, unique = true, columnDefinition = "text")
    private String rawQrBase64;

    private String receiptImageUrl;
    private LocalDateTime scannedAt = LocalDateTime.now();
}