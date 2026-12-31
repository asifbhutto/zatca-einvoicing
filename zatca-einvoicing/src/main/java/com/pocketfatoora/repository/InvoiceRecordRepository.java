package com.pocketfatoora.repository;

import java.math.BigDecimal;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import com.pocketfatoora.entity.InvoiceRecord;

public interface InvoiceRecordRepository extends JpaRepository<InvoiceRecord, Long> {
    @Query("SELECT COALESCE(SUM(i.vatAmount), 0) FROM InvoiceRecord i WHERE i.egsUnitId = :egsUnitId")
    BigDecimal sumCollectedOutputVat(@Param("egsUnitId") Long egsUnitId);
}