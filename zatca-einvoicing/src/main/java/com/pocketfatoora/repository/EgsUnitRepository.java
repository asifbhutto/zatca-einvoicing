package com.pocketfatoora.repository;

import java.util.Optional;
import javax.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import com.pocketfatoora.entity.EgsUnit;

public interface EgsUnitRepository extends JpaRepository<EgsUnit, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EgsUnit e WHERE e.id = :id")
    Optional<EgsUnit> findByIdForUpdate(@Param("id") Long id);
}