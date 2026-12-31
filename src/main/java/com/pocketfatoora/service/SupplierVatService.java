package com.pocketfatoora.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pocketfatoora.entity.SupplierReceipt;
import com.pocketfatoora.repository.InvoiceRecordRepository;
import com.pocketfatoora.repository.SupplierReceiptRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SupplierVatService {

    private final ZatcaQrDecoderService qrDecoderService;
    private final SupplierReceiptRepository supplierReceiptRepository;
    private final InvoiceRecordRepository invoiceRecordRepository;

    @Transactional
    public SupplierReceipt saveSupplierReceiptFromQr(Long egsUnitId, String qrBase64, String receiptImageUrl) {
        String cleanQr = qrBase64.trim();
        if (supplierReceiptRepository.existsByRawQrBase64(cleanQr)) {
            throw new IllegalStateException("This supplier receipt QR code has already been claimed.");
        }

        Map<String, Object> decoded = qrDecoderService.decodeSupplierQr(cleanQr);

        SupplierReceipt receipt = new SupplierReceipt();
        receipt.setEgsUnitId(egsUnitId);
        receipt.setSellerName((String) decoded.get("sellerName"));
        receipt.setSellerVatNumber((String) decoded.get("vatNumber"));
        receipt.setValidSaudiVat(Boolean.TRUE.equals(decoded.get("isValidSaudiVat")));
        receipt.setReceiptTimestamp((String) decoded.get("timestamp"));
        receipt.setTotalWithVat(new BigDecimal(decoded.get("invoiceTotalWithVat").toString())
                .setScale(2, RoundingMode.HALF_UP));
        receipt.setVatAmount(new BigDecimal(decoded.get("vatAmount").toString())
                .setScale(2, RoundingMode.HALF_UP));
        receipt.setRawQrBase64(cleanQr);
        receipt.setReceiptImageUrl(receiptImageUrl);

        return supplierReceiptRepository.save(receipt);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getNetVatSummary(Long egsUnitId) {
        BigDecimal outputVat = invoiceRecordRepository.sumCollectedOutputVat(egsUnitId);
        BigDecimal inputVat = supplierReceiptRepository.sumDeductibleInputVat(egsUnitId);
        BigDecimal netVatPayable = outputVat.subtract(inputVat).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> summary = new HashMap<>();
        summary.put("egsUnitId", egsUnitId);
        summary.put("collectedOutputVatSar", outputVat);
        summary.put("deductibleInputVatSar", inputVat);
        summary.put("netZatcaPayableSar", netVatPayable);
        return summary;
    }

    @Transactional(readOnly = true)
    public List<SupplierReceipt> getReceiptsForShop(Long egsUnitId) {
        return supplierReceiptRepository.findByEgsUnitIdOrderByScannedAtDesc(egsUnitId);
    }
}