package com.sunny.trading.service;

import com.sunny.trading.api.request.CreatePriceAlertRequest;
import com.sunny.trading.domain.MarketPrice;
import com.sunny.trading.domain.PriceAlert;
import com.sunny.trading.event.MarketPriceUpdatedEvent;
import com.sunny.trading.repository.PriceAlertRepository;
import jakarta.transaction.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PriceAlertService {
    private final PriceAlertRepository priceAlertRepository;
    private final UserAccountService userAccountService;
    private final InstrumentService instrumentService;
    private final NotificationService notificationService;
    private final OutboxService outboxService;

    public PriceAlertService(
            PriceAlertRepository priceAlertRepository,
            UserAccountService userAccountService,
            InstrumentService instrumentService,
            NotificationService notificationService,
            OutboxService outboxService
    ) {
        this.priceAlertRepository = priceAlertRepository;
        this.userAccountService = userAccountService;
        this.instrumentService = instrumentService;
        this.notificationService = notificationService;
        this.outboxService = outboxService;
    }

    public PriceAlert create(CreatePriceAlertRequest request) {
        userAccountService.get(request.userId());
        instrumentService.get(request.symbol());
        return priceAlertRepository.save(new PriceAlert(
                request.userId(),
                request.symbol(),
                request.condition(),
                request.triggerPrice()
        ));
    }

    public List<PriceAlert> listByUser(String userId) {
        return priceAlertRepository.findByUserId(userId);
    }

    @Transactional
    @EventListener
    public void onMarketPriceUpdated(MarketPriceUpdatedEvent event) {
        MarketPrice marketPrice = event.marketPrice();
        List<PriceAlert> activeAlerts = priceAlertRepository.findBySymbolAndActiveTrue(marketPrice.getSymbol());
        for (PriceAlert alert : activeAlerts) {
            if (alert.shouldTrigger(marketPrice.getLastTradedPrice())) {
                alert.deactivate();
                outboxService.record(
                        "PRICE_ALERT",
                        alert.getAlertId().toString(),
                        "ALERT_TRIGGERED",
                        Map.of(
                                "alertId", alert.getAlertId().toString(),
                                "userId", alert.getUserId(),
                                "symbol", alert.getSymbol(),
                                "condition", alert.getCondition().name(),
                                "triggerPrice", alert.getTriggerPrice(),
                                "marketPrice", marketPrice.getLastTradedPrice()
                        )
                );
                notificationService.send(
                        alert.getUserId(),
                        alert.getSymbol(),
                        "Price alert triggered for " + alert.getSymbol() + " at " + marketPrice.getLastTradedPrice()
                );
            }
        }
    }
}
