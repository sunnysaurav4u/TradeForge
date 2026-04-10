package com.sunny.trading.service;

import com.sunny.trading.api.request.UpdateMarketPriceRequest;
import com.sunny.trading.domain.MarketPrice;
import com.sunny.trading.event.MarketPriceUpdatedEvent;
import com.sunny.trading.repository.MarketPriceRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class MarketDataService {
    private final MarketPriceRepository marketPriceRepository;
    private final InstrumentService instrumentService;
    private final ApplicationEventPublisher eventPublisher;

    public MarketDataService(MarketPriceRepository marketPriceRepository, InstrumentService instrumentService, ApplicationEventPublisher eventPublisher) {
        this.marketPriceRepository = marketPriceRepository;
        this.instrumentService = instrumentService;
        this.eventPublisher = eventPublisher;
    }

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
