package com.sunny.trading.repository;

import com.sunny.trading.domain.PriceAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PriceAlertRepository extends JpaRepository<PriceAlert, UUID> {
    List<PriceAlert> findByUserId(String userId);
    List<PriceAlert> findBySymbolAndActiveTrue(String symbol);
}
