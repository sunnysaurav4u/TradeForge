package com.sunny.trading.service;

import com.sunny.trading.api.request.UpdateMarketPriceRequest;
import com.sunny.trading.domain.MarketPrice;
import com.sunny.trading.event.MarketPriceUpdatedEvent;
import com.sunny.trading.repository.MarketPriceRepository;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class MarketDataService {
    private final MarketPriceRepository marketPriceRepository;
    private final InstrumentService instrumentService;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;

    public MarketDataService(
            MarketPriceRepository marketPriceRepository,
            InstrumentService instrumentService,
            ApplicationEventPublisher eventPublisher,
            OutboxService outboxService
    ) {
        this.marketPriceRepository = marketPriceRepository;
        this.instrumentService = instrumentService;
        this.eventPublisher = eventPublisher;
        this.outboxService = outboxService;
    }

    @Transactional
    public MarketPrice update(UpdateMarketPriceRequest request) {
        instrumentService.get(request.symbol());
        MarketPrice marketPrice = new MarketPrice(
                request.symbol(),
                request.lastTradedPrice(),
                request.dayHigh(),
                request.dayLow(),
                request.volume(),
                Instant.now()
        );
        MarketPrice savedPrice = marketPriceRepository.save(marketPrice);
        outboxService.record(
                "MARKET_PRICE",
                savedPrice.getSymbol(),
                "MARKET_PRICE_UPDATED",
                Map.of(
                        "symbol", savedPrice.getSymbol(),
                        "lastTradedPrice", savedPrice.getLastTradedPrice(),
                        "dayHigh", savedPrice.getDayHigh(),
                        "dayLow", savedPrice.getDayLow(),
                        "volume", savedPrice.getVolume(),
                        "updatedAt", savedPrice.getUpdatedAt().toString()
                )
        );
        eventPublisher.publishEvent(new MarketPriceUpdatedEvent(savedPrice));
        return savedPrice;
    }

    public MarketPrice get(String symbol) {
        return marketPriceRepository.findById(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Market price not found for symbol: " + symbol));
    }

    public List<MarketPrice> list() {
        return marketPriceRepository.findAll();
    }
}
