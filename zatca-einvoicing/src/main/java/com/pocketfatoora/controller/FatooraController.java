package com.pocketfatoora.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.pocketfatoora.dto.InvoiceCreateRequest;
import com.pocketfatoora.dto.OnboardRequest;
import com.pocketfatoora.dto.PlanStatusResponse;
import com.pocketfatoora.entity.EgsUnit;
import com.pocketfatoora.entity.InvoiceRecord;
import com.pocketfatoora.entity.SupplierReceipt;
import com.pocketfatoora.repository.EgsUnitRepository;
import com.pocketfatoora.repository.InvoiceRecordRepository;
import com.pocketfatoora.service.FatooraWorkflowService;
import com.pocketfatoora.service.PdfGeneratorService;
import com.pocketfatoora.service.SupplierVatService;
import com.pocketfatoora.service.ZatcaQrDecoderService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/fatoora")
@RequiredArgsConstructor
public class FatooraController {

    private final FatooraWorkflowService workflowService;
    private final ZatcaQrDecoderService qrDecoderService;
    private final SupplierVatService supplierVatService;
    private final InvoiceRecordRepository invoiceRecordRepository;
    private final EgsUnitRepository egsUnitRepository;
    private final PdfGeneratorService pdfGeneratorService;

    @PostMapping("/onboard")
    public ResponseEntity<EgsUnit> onboard(@RequestBody OnboardRequest request) throws Exception {
        return ResponseEntity.ok(workflowService.onboardDevice(request));
    }

    @PostMapping("/activate/{egsUnitId}")
    public ResponseEntity<EgsUnit> activate(@PathVariable Long egsUnitId) throws Exception {
        return ResponseEntity.ok(workflowService.activateProductionCsid(egsUnitId));
    }

    @PostMapping("/invoices")
    public ResponseEntity<InvoiceRecord> createInvoice(@RequestBody InvoiceCreateRequest request) throws Exception {
        return ResponseEntity.ok(workflowService.issueSimplifiedInvoice(request));
    }

    @GetMapping("/invoices/{invoiceId}/pdf")
    public ResponseEntity<byte[]> getInvoicePdf(@PathVariable Long invoiceId) throws Exception {
        InvoiceRecord invoice = invoiceRecordRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        EgsUnit unit = egsUnitRepository.findById(invoice.getEgsUnitId())
                .orElseThrow(() -> new IllegalArgumentException("EGS Unit not found"));

        byte[] pdf = pdfGeneratorService.generateInvoicePdf(invoice, unit);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + invoice.getInvoiceNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/supplier-receipts/decode-qr")
    public ResponseEntity<Map<String, Object>> decodeSupplierQr(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(qrDecoderService.decodeSupplierQr(body.get("qrBase64")));
    }

    @PostMapping("/supplier-receipts")
    public ResponseEntity<SupplierReceipt> saveSupplierReceipt(@RequestBody Map<String, Object> body) {
        Long egsUnitId = Long.valueOf(body.get("egsUnitId").toString());
        String qrBase64 = body.get("qrBase64").toString();
        String receiptImageUrl = body.get("receiptImageUrl") != null
                ? body.get("receiptImageUrl").toString() : null;

        return ResponseEntity.ok(supplierVatService.saveSupplierReceiptFromQr(egsUnitId, qrBase64, receiptImageUrl));
    }

    @GetMapping("/supplier-receipts/{egsUnitId}")
    public ResponseEntity<List<SupplierReceipt>> listSupplierReceipts(@PathVariable Long egsUnitId) {
        return ResponseEntity.ok(supplierVatService.getReceiptsForShop(egsUnitId));
    }

    @GetMapping("/vat-summary/{egsUnitId}")
    public ResponseEntity<Map<String, Object>> getVatSummary(@PathVariable Long egsUnitId) {
        return ResponseEntity.ok(supplierVatService.getNetVatSummary(egsUnitId));
    }

    @GetMapping("/plan/{egsUnitId}")
    public ResponseEntity<PlanStatusResponse> getPlan(@PathVariable Long egsUnitId) {
        EgsUnit unit = egsUnitRepository.findById(egsUnitId)
                .orElseThrow(() -> new IllegalArgumentException("EGS Unit not found"));

        PlanStatusResponse res = new PlanStatusResponse();
        res.setEgsUnitId(unit.getId());
        res.setPlanType(unit.getPlanType());
        res.setMonthlyInvoiceCount(unit.getMonthlyInvoiceCount());
        res.setMonthlyLimit("FREE".equals(unit.getPlanType()) ? 20 : -1);
        res.setPlanExpiryDate(unit.getPlanExpiryDate() != null
                ? unit.getPlanExpiryDate().toString() : null);
        res.setQuotaResetDate(unit.getQuotaResetDate() != null
                ? unit.getQuotaResetDate().toString() : null);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/plan/upgrade/{egsUnitId}")
    public ResponseEntity<PlanStatusResponse> upgradePlan(
            @PathVariable Long egsUnitId,
            @RequestBody Map<String, String> body) {
        EgsUnit unit = egsUnitRepository.findById(egsUnitId)
                .orElseThrow(() -> new IllegalArgumentException("EGS Unit not found"));
        String plan = body.getOrDefault("planType", "ANNUAL");
        if (!"ANNUAL".equals(plan) && !"PILOT".equals(plan)) {
            throw new IllegalArgumentException("planType must be ANNUAL or PILOT");
        }
        unit.setPlanType(plan);
        unit.setPlanExpiryDate(LocalDate.now().plusYears(1));
        EgsUnit saved = egsUnitRepository.save(unit);

        PlanStatusResponse res = new PlanStatusResponse();
        res.setEgsUnitId(saved.getId());
        res.setPlanType(saved.getPlanType());
        res.setMonthlyInvoiceCount(saved.getMonthlyInvoiceCount());
        res.setMonthlyLimit(-1);
        res.setPlanExpiryDate(saved.getPlanExpiryDate().toString());
        res.setQuotaResetDate(saved.getQuotaResetDate() != null
                ? saved.getQuotaResetDate().toString() : null);
        return ResponseEntity.ok(res);
    }
}