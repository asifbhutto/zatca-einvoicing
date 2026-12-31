package com.pocketfatoora.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pocketfatoora.dto.InvoiceCreateRequest;
import com.pocketfatoora.dto.OnboardRequest;
import com.pocketfatoora.entity.EgsUnit;
import com.pocketfatoora.entity.InvoiceRecord;
import com.pocketfatoora.entity.User;
import com.pocketfatoora.repository.EgsUnitRepository;
import com.pocketfatoora.repository.InvoiceRecordRepository;
import com.pocketfatoora.repository.UserRepository;
import com.pocketfatoora.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FatooraWorkflowService {

    private final EgsUnitRepository egsUnitRepository;
    private final InvoiceRecordRepository invoiceRecordRepository;
    private final UserRepository userRepository;
    private final ZatcaR349SdkBridge sdkBridge;
    private final ZatcaApiClient zatcaApiClient;
    private final UblInvoiceBuilderService xmlBuilder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final int FREE_MONTHLY_LIMIT = 20;

    @Value("${zatca.environment:simulation}")
    private String environment;

    private Long currentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtAuthFilter.AuthPrincipal) {
            return ((JwtAuthFilter.AuthPrincipal) principal).getUserId();
        }
        return null;
    }

    @Transactional
    public EgsUnit onboardDevice(OnboardRequest req) throws Exception {
        String deviceUuid = UUID.randomUUID().toString();
        String commonName = "TST-" + req.getVatNumber() + "-" + deviceUuid.substring(0, 8);
        String serialNumber = "1-PocketFatoora|2-1.0|3-" + deviceUuid;

        boolean isSandbox = "sandbox".equalsIgnoreCase(environment);
        boolean isSimulation = "simulation".equalsIgnoreCase(environment);

        Map<String, String> csrData = sdkBridge.generateCsrAndKey(
                commonName, serialNumber, req.getVatNumber(),
                req.getBranchName(), req.getBusinessName(),
                isSandbox, isSimulation
        );

        String base64Csr = Base64.getEncoder().encodeToString(
                csrData.get("csr").getBytes(StandardCharsets.UTF_8)
        );

        Map<String, Object> complianceRes = zatcaApiClient.requestComplianceCsid(base64Csr, req.getOtp());

        EgsUnit unit = new EgsUnit();
        unit.setBusinessName(req.getBusinessName());
        unit.setVatNumber(req.getVatNumber());
        unit.setCrn(req.getCrn() != null ? req.getCrn() : "1010000000");
        unit.setBranchName(req.getBranchName());
        unit.setDeviceUuid(deviceUuid);
        unit.setPrivateKeyPem(csrData.get("privateKey"));
        unit.setComplianceToken((String) complianceRes.get("binarySecurityToken"));
        unit.setComplianceSecret((String) complianceRes.get("secret"));
        unit.setComplianceRequestId(Long.valueOf(complianceRes.get("requestID").toString()));
        unit.setLastIcv(0L);
        unit.setLastInvoiceHash(UblInvoiceBuilderService.GENESIS_PIH);

        unit.setStreetName(req.getStreetName() != null ? req.getStreetName() : "King Fahd Rd");
        unit.setBuildingNumber(req.getBuildingNumber() != null ? req.getBuildingNumber() : "1234");
        unit.setDistrict(req.getDistrict() != null ? req.getDistrict() : "Al Olaya");
        unit.setCity(req.getCity() != null ? req.getCity() : "Riyadh");
        unit.setPostalCode(req.getPostalCode() != null ? req.getPostalCode() : "12211");

        unit.setPlanType("FREE");
        unit.setMonthlyInvoiceCount(0);
        unit.setQuotaResetDate(LocalDate.now().plusMonths(1));

        sdkBridge.prepareSdkCertificates(unit.getComplianceToken(), unit.getPrivateKeyPem());
        EgsUnit saved = egsUnitRepository.save(unit);

        // Link authenticated user to this EGS unit
        Long userId = currentUserId();
        if (userId != null) {
            userRepository.findById(userId).ifPresent(user -> {
                user.setEgsUnitId(saved.getId());
                userRepository.save(user);
            });
        }

        return saved;
    }

    // activateProductionCsid unchanged — keep your current method

    @Transactional
    public EgsUnit activateProductionCsid(Long egsUnitId) throws Exception {
        EgsUnit unit = egsUnitRepository.findByIdForUpdate(egsUnitId)
                .orElseThrow(() -> new IllegalArgumentException("EGS Unit not found"));

        sdkBridge.prepareSdkCertificates(unit.getComplianceToken(), unit.getPrivateKeyPem());

        String[][] complianceSamples = {
            {"SMP-STD-INV", "388", "0100000", "Standard Invoice", null, null},
            {"SMP-STD-CRN", "381", "0100000", "Standard Credit Note", "Goods returned", "INV-00001"},
            {"SMP-STD-DBN", "383", "0100000", "Standard Debit Note", "Price correction", "INV-00001"},
            {"SMP-SIM-INV", "388", "0200000", "Simplified Invoice", null, null},
            {"SMP-SIM-CRN", "381", "0200000", "Simplified Credit Note", "Goods returned", "INV-00001"},
            {"SMP-SIM-DBN", "383", "0200000", "Simplified Debit Note", "Price correction", "INV-00001"}
        };

        for (String[] sample : complianceSamples) {
            String invoiceNumber = sample[0];
            String invoiceTypeCode = sample[1];
            String invoiceTypeName = sample[2];
            String description = sample[3];
            String instructionNote = sample[4];
            String billingReferenceId = sample[5];

            boolean isStandard = "0100000".equals(invoiceTypeName);

            String buyerName = isStandard ? "Compliance Buyer" : null;
            String buyerVatNumber = isStandard ? "300000000000003" : null;
            String buyerCrn = isStandard ? "1010000000" : null;
            String buyerStreet = isStandard ? "King Fahd Rd" : null;
            String buyerBuilding = isStandard ? "1234" : null;
            String buyerDistrict = isStandard ? "Al Olaya" : null;
            String buyerCity = isStandard ? "Riyadh" : null;
            String buyerPostal = isStandard ? "12211" : null;

            String sampleUuid = UUID.randomUUID().toString();
            String sampleXml = xmlBuilder.buildComplianceSampleXml(
                    invoiceNumber, sampleUuid, 1L,
                    UblInvoiceBuilderService.GENESIS_PIH,
                    unit.getBusinessName(), unit.getVatNumber(), unit.getCrn(),
                    unit.getStreetName(), unit.getBuildingNumber(),
                    unit.getDistrict(), unit.getCity(), unit.getPostalCode(),
                    invoiceTypeCode, invoiceTypeName,
                    instructionNote, billingReferenceId,
                    buyerName, buyerVatNumber, buyerCrn,
                    buyerStreet, buyerBuilding, buyerDistrict,
                    buyerCity, buyerPostal,
                    description, BigDecimal.ONE, new BigDecimal("100.00")
            );

            Map<String, String> signedData = sdkBridge.signAndBuildRequest(sampleXml);
            @SuppressWarnings("unchecked")
            Map<String, String> reqPayload = objectMapper.readValue(
                    signedData.get("apiRequestJson"), Map.class);

            zatcaApiClient.submitComplianceInvoice(
                    unit.getComplianceToken(),
                    unit.getComplianceSecret(),
                    reqPayload.get("invoiceHash"),
                    reqPayload.get("uuid"),
                    reqPayload.get("invoice")
            );
        }

        Map<String, Object> prodRes = zatcaApiClient.requestProductionCsid(
                unit.getComplianceToken(),
                unit.getComplianceSecret(),
                unit.getComplianceRequestId()
        );

        unit.setProductionToken((String) prodRes.get("binarySecurityToken"));
        unit.setProductionSecret((String) prodRes.get("secret"));

        sdkBridge.prepareSdkCertificates(unit.getProductionToken(), unit.getPrivateKeyPem());

        return egsUnitRepository.save(unit);
    }

    @Transactional
    public InvoiceRecord issueSimplifiedInvoice(InvoiceCreateRequest req) throws Exception {
        EgsUnit unit = egsUnitRepository.findByIdForUpdate(req.getEgsUnitId())
                .orElseThrow(() -> new IllegalArgumentException("EGS Unit not found"));

        if ("FREE".equals(unit.getPlanType()) && unit.getMonthlyInvoiceCount() >= FREE_MONTHLY_LIMIT) {
            throw new IllegalStateException(
                    "Free plan limit (20 invoices/month) reached. Upgrade to Annual for unlimited invoices.");
        }

        String activeToken = unit.getProductionToken() != null ? unit.getProductionToken() : unit.getComplianceToken();
        String activeSecret = unit.getProductionSecret() != null ? unit.getProductionSecret() : unit.getComplianceSecret();

        sdkBridge.prepareSdkCertificates(activeToken, unit.getPrivateKeyPem());

        long nextIcv = unit.getLastIcv() + 1;
        String uuid = UUID.randomUUID().toString();
        String invoiceNumber = "INV-" + String.format("%05d", nextIcv);

        String rawXml = xmlBuilder.buildSimplifiedInvoiceXml(
                invoiceNumber, uuid, nextIcv, unit.getLastInvoiceHash(),
                unit.getBusinessName(), unit.getVatNumber(), unit.getCrn(),
                unit.getStreetName(), unit.getBuildingNumber(), unit.getDistrict(),
                unit.getCity(), unit.getPostalCode(),
                req.getItemName(), req.getQuantity(), req.getUnitPriceExclVat()
        );

        Map<String, String> signedData = sdkBridge.signAndBuildRequest(rawXml);
        @SuppressWarnings("unchecked")
        Map<String, String> reqPayload = objectMapper.readValue(signedData.get("apiRequestJson"), Map.class);

        Map<String, Object> zatcaRes = zatcaApiClient.reportSimplifiedInvoice(
                activeToken, activeSecret,
                reqPayload.get("invoiceHash"),
                reqPayload.get("uuid"),
                reqPayload.get("invoice")
        );

        unit.setLastIcv(nextIcv);
        unit.setLastInvoiceHash(reqPayload.get("invoiceHash"));
        unit.setMonthlyInvoiceCount(unit.getMonthlyInvoiceCount() + 1);
        egsUnitRepository.save(unit);

        BigDecimal subtotal = req.getUnitPriceExclVat().multiply(req.getQuantity())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal vat = subtotal.multiply(new BigDecimal("0.15"))
                .setScale(2, RoundingMode.HALF_UP);

        InvoiceRecord record = new InvoiceRecord();
        record.setEgsUnitId(unit.getId());
        record.setInvoiceNumber(invoiceNumber);
        record.setUuid(uuid);
        record.setIcv(nextIcv);
        record.setInvoiceHash(reqPayload.get("invoiceHash"));
        record.setItemName(req.getItemName());
        record.setSubtotal(subtotal);
        record.setVatAmount(vat);
        record.setTotalAmount(subtotal.add(vat));
        record.setSignedXml(signedData.get("signedXml"));
        record.setZatcaStatus(String.valueOf(zatcaRes.get("reportingStatus")));
        record.setQrCodeBase64(extractQrFromSignedXml(signedData.get("signedXml")));

        return invoiceRecordRepository.save(record);
    }

    private String extractQrFromSignedXml(String signedXml) {
        if (signedXml == null) return "";
        int qrRefStart = signedXml.indexOf("<cbc:ID>QR</cbc:ID>");
        if (qrRefStart < 0) return "";
        int embStart = signedXml.indexOf("<cbc:EmbeddedDocumentBinaryObject", qrRefStart);
        if (embStart < 0) return "";
        int valueStart = signedXml.indexOf(">", embStart) + 1;
        int valueEnd = signedXml.indexOf("</cbc:EmbeddedDocumentBinaryObject>", valueStart);
        return valueEnd > valueStart ? signedXml.substring(valueStart, valueEnd).trim() : "";
    }
}