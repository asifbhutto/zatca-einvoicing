package com.pocketfatoora.repository;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import com.pocketfatoora.entity.SupplierReceipt;

public interface SupplierReceiptRepository extends JpaRepository<SupplierReceipt, Long> {
    List<SupplierReceipt> findByEgsUnitIdOrderByScannedAtDesc(Long egsUnitId);
    boolean existsByRawQrBase64(String rawQrBase64);

    @Query("SELECT COALESCE(SUM(s.vatAmount), 0) FROM SupplierReceipt s WHERE s.egsUnitId = :egsUnitId AND s.validSaudiVat = true")
    BigDecimal sumDeductibleInputVat(@Param("egsUnitId") Long egsUnitId);
}