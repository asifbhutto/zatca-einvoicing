package com.pocketfatoora.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import javax.persistence.*;
import lombok.Data;

@Entity
@Table(name = "egs_units")
@Data
public class EgsUnit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String businessName;

    @Column(nullable = false, length = 15)
    private String vatNumber;

    @Column(nullable = false, length = 20)
    private String crn;

    @Column(nullable = false)
    private String branchName;

    @Column(nullable = false, unique = true)
    private String deviceUuid;

    @Lob
    private String privateKeyPem;

    @Lob
    private String complianceToken;
    private String complianceSecret;
    private Long complianceRequestId;

    @Lob
    private String productionToken;
    private String productionSecret;

    @Column(nullable = false)
    private Long lastIcv = 0L;

    @Column(nullable = false, length = 256)
    private String lastInvoiceHash;

    private String streetName;
    private String buildingNumber;
    private String district;
    private String city;
    private String postalCode;

    // Pricing plan fields
    @Column(nullable = false, length = 20)
    private String planType = "FREE"; // FREE, ANNUAL, PILOT

    @Column(nullable = false)
    private Integer monthlyInvoiceCount = 0;

    private LocalDate planExpiryDate; // null for FREE
    private LocalDate quotaResetDate; // next reset date

    private LocalDateTime createdAt = LocalDateTime.now();
}