package com.powertech.stock.repositories;

import com.powertech.stock.entities.BonRetrait;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BonRetraitRepository extends JpaRepository<BonRetrait, Long> {
    Optional<BonRetrait> findByCode(String code);
    List<BonRetrait> findByCommandeClientId(Long commandeClientId);
    List<BonRetrait> findByStockeurNomAndDateRetraitBetween(String nom, LocalDateTime debut, LocalDateTime fin);
}