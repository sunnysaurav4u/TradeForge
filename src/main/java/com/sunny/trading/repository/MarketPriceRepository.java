package com.sunny.trading.repository;

import com.sunny.trading.domain.MarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, String> {
}
