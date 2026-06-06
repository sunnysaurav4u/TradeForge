package com.sunny.trading;

import com.sunny.trading.api.request.CreateInstrumentRequest;
import com.sunny.trading.api.request.CreatePriceAlertRequest;
import com.sunny.trading.api.request.CreateUserRequest;
import com.sunny.trading.api.request.DepositFundsRequest;
import com.sunny.trading.api.request.ExecuteOrderRequest;
import com.sunny.trading.api.request.PlaceOrderRequest;
import com.sunny.trading.api.request.UpdateMarketPriceRequest;
import com.sunny.trading.domain.AlertCondition;
import com.sunny.trading.api.response.HoldingResponse;
import com.sunny.trading.domain.AssetType;
import com.sunny.trading.domain.LedgerEntryType;
import com.sunny.trading.domain.NotificationStatus;
import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.OrderStatus;
import com.sunny.trading.domain.OrderType;
import com.sunny.trading.domain.OutboxEventStatus;
import com.sunny.trading.domain.PriceAlert;
import com.sunny.trading.domain.TradeOrder;
import com.sunny.trading.domain.TradeNotification;
import com.sunny.trading.domain.UserRole;
import com.sunny.trading.domain.Wallet;
import com.sunny.trading.repository.PriceAlertRepository;
import com.sunny.trading.repository.LedgerEntryRepository;
import com.sunny.trading.repository.TradeNotificationRepository;
import com.sunny.trading.repository.TradeOrderRepository;
import com.sunny.trading.repository.HoldingRepository;
import com.sunny.trading.repository.OutboxEventRepository;
import com.sunny.trading.repository.WalletRepository;
import com.sunny.trading.service.InstrumentService;
import com.sunny.trading.service.MarketDataService;
import com.sunny.trading.service.OrderService;
import com.sunny.trading.service.OutboxPublisher;
import com.sunny.trading.service.PortfolioService;
import com.sunny.trading.service.PriceAlertService;
import com.sunny.trading.service.UserAccountService;
import com.sunny.trading.service.WalletService;
import com.sunny.trading.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TradingFlowIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private UserAccountService userAccountService;

    @Autowired
    private InstrumentService instrumentService;

    @Autowired
    private MarketDataService marketDataService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private TradeOrderRepository tradeOrderRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private PriceAlertService priceAlertService;

    @Autowired
    private PriceAlertRepository priceAlertRepository;

    @Autowired
    private TradeNotificationRepository tradeNotificationRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OutboxPublisher outboxPublisher;

    @Test
    void limitBuyOrderPartialExecutionsUpdateWalletAndPortfolio() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("BTC-INR", "Bitcoin INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "BTC-INR",
                new BigDecimal("100.0000"),
                new BigDecimal("110.0000"),
                new BigDecimal("95.0000"),
                1000L
        ));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("1000.0000")));

        TradeOrder placedOrder = orderService.place(
                new PlaceOrderRequest(
                        "trader1",
                        "BTC-INR",
                        OrderSide.BUY,
                        OrderType.LIMIT,
                        2L,
                        new BigDecimal("90.0000")
                ),
                "order-trader1-btc-001"
        );

        Wallet walletAfterPlacement = walletService.get("trader1");
        assertThat(placedOrder.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(placedOrder.getReservedCash()).isEqualByComparingTo("180.0000");
        assertThat(walletAfterPlacement.getAvailableCash()).isEqualByComparingTo("820.0000");
        assertThat(walletAfterPlacement.getHeldCash()).isEqualByComparingTo("180.0000");

        TradeOrder partiallyFilledOrder = orderService.executeOpenOrder(
                placedOrder.getOrderId(),
                new ExecuteOrderRequest(1L, new BigDecimal("85.0000"))
        );

        Wallet walletAfterFirstExecution = walletService.get("trader1");
        assertThat(partiallyFilledOrder.getStatus()).isEqualTo(OrderStatus.PARTIALLY_FILLED);
        assertThat(partiallyFilledOrder.getFilledQuantity()).isEqualTo(1L);
        assertThat(partiallyFilledOrder.getRemainingQuantity()).isEqualTo(1L);
        assertThat(partiallyFilledOrder.getReservedCash()).isEqualByComparingTo("90.0000");
        assertThat(walletAfterFirstExecution.getAvailableCash()).isEqualByComparingTo("825.0000");
        assertThat(walletAfterFirstExecution.getHeldCash()).isEqualByComparingTo("90.0000");

        TradeOrder executedOrder = orderService.executeOpenOrder(
                placedOrder.getOrderId(),
                new ExecuteOrderRequest(1L, new BigDecimal("88.0000"))
        );

        Wallet walletAfterSecondExecution = walletService.get("trader1");
        List<HoldingResponse> holdings = portfolioService.listByUser("trader1");

        assertThat(executedOrder.getStatus()).isEqualTo(OrderStatus.EXECUTED);
        assertThat(executedOrder.getFilledQuantity()).isEqualTo(2L);
        assertThat(executedOrder.getRemainingQuantity()).isEqualTo(0L);
        assertThat(executedOrder.getExecutedPrice()).isEqualByComparingTo("86.5000");
        assertThat(executedOrder.getReservedCash()).isEqualByComparingTo("0.0000");

        assertThat(walletAfterSecondExecution.getAvailableCash()).isEqualByComparingTo("827.0000");
        assertThat(walletAfterSecondExecution.getHeldCash()).isEqualByComparingTo("0.0000");
        assertThat(walletAfterSecondExecution.getTotalCash()).isEqualByComparingTo("827.0000");

        assertThat(holdings).hasSize(1);
        HoldingResponse holding = holdings.get(0);
        assertThat(holding.userId()).isEqualTo("trader1");
        assertThat(holding.symbol()).isEqualTo("BTC-INR");
        assertThat(holding.quantity()).isEqualTo(2L);
        assertThat(holding.averagePrice()).isEqualByComparingTo("86.5000");
        assertThat(holding.currentMarketPrice()).isEqualByComparingTo("100.0000");
        assertThat(holding.marketValue()).isEqualByComparingTo("200.0000");
        assertThat(holding.unrealizedPnl()).isEqualByComparingTo("27.0000");
        assertThat(holding.totalPnl()).isEqualByComparingTo("27.0000");

        assertThat(tradeOrderRepository.findByUserIdOrderByCreatedAtDesc("trader1")).hasSize(1);
        assertThat(ledgerEntryRepository.findByUserIdOrderByCreatedAtDesc("trader1"))
                .extracting(entry -> entry.getType())
                .containsExactly(
                        LedgerEntryType.CASH_RELEASE,
                        LedgerEntryType.HELD_CASH_CONSUMED,
                        LedgerEntryType.CASH_RELEASE,
                        LedgerEntryType.HELD_CASH_CONSUMED,
                        LedgerEntryType.CASH_HOLD,
                        LedgerEntryType.CASH_DEPOSIT
                );
        assertThat(outboxEventRepository.findByAggregateIdOrderByCreatedAtAsc(placedOrder.getOrderId().toString()))
                .extracting(event -> event.getEventType())
                .containsExactly("ORDER_PLACED", "ORDER_EXECUTED", "ORDER_EXECUTED");
    }

    @Test
    void sameIdempotencyKeyReturnsExistingOrderWithoutDuplicatingStateChanges() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("ETH-INR", "Ethereum INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "ETH-INR",
                new BigDecimal("200.0000"),
                new BigDecimal("210.0000"),
                new BigDecimal("190.0000"),
                1000L
        ));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("500.0000")));

        PlaceOrderRequest request = new PlaceOrderRequest(
                "trader1",
                "ETH-INR",
                OrderSide.BUY,
                OrderType.LIMIT,
                1L,
                new BigDecimal("150.0000")
        );

        TradeOrder firstOrder = orderService.place(request, "order-trader1-eth-001");
        TradeOrder secondOrder = orderService.place(request, "order-trader1-eth-001");

        Wallet wallet = walletService.get("trader1");

        assertThat(secondOrder.getOrderId()).isEqualTo(firstOrder.getOrderId());
        assertThat(tradeOrderRepository.findByUserIdOrderByCreatedAtDesc("trader1")).hasSize(1);
        assertThat(wallet.getAvailableCash()).isEqualByComparingTo("350.0000");
        assertThat(wallet.getHeldCash()).isEqualByComparingTo("150.0000");
        assertThat(ledgerEntryRepository.findByUserIdOrderByCreatedAtDesc("trader1")).hasSize(2);
    }

    @Test
    void cancellingOpenLimitBuyOrderReleasesHeldCash() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("SOL-INR", "Solana INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "SOL-INR",
                new BigDecimal("160.0000"),
                new BigDecimal("170.0000"),
                new BigDecimal("150.0000"),
                500L
        ));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("1000.0000")));

        TradeOrder placedOrder = orderService.place(
                new PlaceOrderRequest(
                        "trader1",
                        "SOL-INR",
                        OrderSide.BUY,
                        OrderType.LIMIT,
                        2L,
                        new BigDecimal("140.0000")
                ),
                "order-trader1-sol-001"
        );

        Wallet walletAfterPlacement = walletService.get("trader1");
        assertThat(walletAfterPlacement.getAvailableCash()).isEqualByComparingTo("720.0000");
        assertThat(walletAfterPlacement.getHeldCash()).isEqualByComparingTo("280.0000");

        TradeOrder cancelledOrder = orderService.cancel("trader1", placedOrder.getOrderId());
        Wallet walletAfterCancellation = walletService.get("trader1");

        assertThat(cancelledOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelledOrder.getCancelledAt()).isNotNull();
        assertThat(cancelledOrder.getReservedCash()).isEqualByComparingTo("0.0000");
        assertThat(walletAfterCancellation.getAvailableCash()).isEqualByComparingTo("1000.0000");
        assertThat(walletAfterCancellation.getHeldCash()).isEqualByComparingTo("0.0000");

        assertThat(ledgerEntryRepository.findByUserIdOrderByCreatedAtDesc("trader1"))
                .extracting(entry -> entry.getType())
                .containsExactly(
                        LedgerEntryType.CASH_RELEASE,
                        LedgerEntryType.CASH_HOLD,
                        LedgerEntryType.CASH_DEPOSIT
                );
        assertThat(outboxEventRepository.findByAggregateIdOrderByCreatedAtAsc(placedOrder.getOrderId().toString()))
                .extracting(event -> event.getEventType())
                .containsExactly("ORDER_PLACED", "ORDER_CANCELLED");
    }

    @Test
    void sellExecutionCreditsWalletAndAccumulatesRealizedPnl() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("ETH-INR", "Ethereum INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "ETH-INR",
                new BigDecimal("100.0000"),
                new BigDecimal("105.0000"),
                new BigDecimal("95.0000"),
                1000L
        ));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("1000.0000")));

        TradeOrder buyOrder = orderService.place(
                new PlaceOrderRequest(
                        "trader1",
                        "ETH-INR",
                        OrderSide.BUY,
                        OrderType.MARKET,
                        2L,
                        null
                ),
                "order-trader1-eth-buy-001"
        );

        Wallet walletAfterBuy = walletService.get("trader1");
        assertThat(buyOrder.getStatus()).isEqualTo(OrderStatus.EXECUTED);
        assertThat(walletAfterBuy.getAvailableCash()).isEqualByComparingTo("800.0000");

        marketDataService.update(new UpdateMarketPriceRequest(
                "ETH-INR",
                new BigDecimal("130.0000"),
                new BigDecimal("135.0000"),
                new BigDecimal("120.0000"),
                1200L
        ));

        TradeOrder sellOrder = orderService.place(
                new PlaceOrderRequest(
                        "trader1",
                        "ETH-INR",
                        OrderSide.SELL,
                        OrderType.MARKET,
                        1L,
                        null
                ),
                "order-trader1-eth-sell-001"
        );

        Wallet walletAfterSell = walletService.get("trader1");
        List<HoldingResponse> holdings = portfolioService.listByUser("trader1");

        assertThat(sellOrder.getStatus()).isEqualTo(OrderStatus.EXECUTED);
        assertThat(sellOrder.getExecutedPrice()).isEqualByComparingTo("130.0000");
        assertThat(walletAfterSell.getAvailableCash()).isEqualByComparingTo("930.0000");
        assertThat(walletAfterSell.getHeldCash()).isEqualByComparingTo("0.0000");

        assertThat(holdings).hasSize(1);
        HoldingResponse holding = holdings.get(0);
        assertThat(holding.quantity()).isEqualTo(1L);
        assertThat(holding.averagePrice()).isEqualByComparingTo("100.0000");
        assertThat(holding.realizedPnl()).isEqualByComparingTo("30.0000");
        assertThat(holding.currentMarketPrice()).isEqualByComparingTo("130.0000");
        assertThat(holding.unrealizedPnl()).isEqualByComparingTo("30.0000");
        assertThat(holding.totalPnl()).isEqualByComparingTo("60.0000");

        assertThat(ledgerEntryRepository.findByUserIdOrderByCreatedAtDesc("trader1"))
                .extracting(entry -> entry.getType())
                .containsExactly(
                        LedgerEntryType.ORDER_SELL_CREDIT,
                        LedgerEntryType.ORDER_BUY_DEBIT,
                        LedgerEntryType.CASH_DEPOSIT
                );
        assertThat(outboxEventRepository.findByAggregateIdOrderByCreatedAtAsc(sellOrder.getOrderId().toString()))
                .extracting(event -> event.getEventType())
                .containsExactly("ORDER_EXECUTED");
    }

    @Test
    void marketPriceUpdateTriggersAlertAndCreatesNotification() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("ADA-INR", "Cardano INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "ADA-INR",
                new BigDecimal("95.0000"),
                new BigDecimal("100.0000"),
                new BigDecimal("90.0000"),
                800L
        ));

        PriceAlert alert = priceAlertService.create(new CreatePriceAlertRequest(
                "trader1",
                "ADA-INR",
                AlertCondition.ABOVE,
                new BigDecimal("100.0000")
        ));

        marketDataService.update(new UpdateMarketPriceRequest(
                "ADA-INR",
                new BigDecimal("101.0000"),
                new BigDecimal("105.0000"),
                new BigDecimal("95.0000"),
                900L
        ));

        PriceAlert savedAlert = priceAlertRepository.findById(alert.getAlertId()).orElseThrow();
        List<TradeNotification> notifications = tradeNotificationRepository.findByUserIdOrderByCreatedAtDesc("trader1");

        assertThat(savedAlert.isActive()).isFalse();
        assertThat(notifications).hasSize(1);
        assertThat(notifications.get(0).getSymbol()).isEqualTo("ADA-INR");
        assertThat(notifications.get(0).getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(notifications.get(0).getMessage()).contains("Price alert triggered for ADA-INR");
        assertThat(notifications.get(0).getMessage()).contains("101.0000");
        assertThat(outboxEventRepository.findAll())
                .extracting(event -> event.getEventType())
                .contains("MARKET_PRICE_UPDATED", "ALERT_TRIGGERED", "NOTIFICATION_SENT");
    }

    @Test
    void staleWalletUpdateIsRejectedByOptimisticLocking() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("1000.0000")));

        Wallet firstSnapshot = walletRepository.findById("trader1").orElseThrow();
        Wallet staleSnapshot = walletRepository.findById("trader1").orElseThrow();

        firstSnapshot.debit(new BigDecimal("100.0000"));
        walletRepository.saveAndFlush(firstSnapshot);

        staleSnapshot.debit(new BigDecimal("50.0000"));
        org.junit.jupiter.api.Assertions.assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () -> walletRepository.saveAndFlush(staleSnapshot)
        );
    }

    @Test
    void staleHoldingUpdateIsRejectedByOptimisticLocking() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("XRP-INR", "XRP INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "XRP-INR",
                new BigDecimal("50.0000"),
                new BigDecimal("55.0000"),
                new BigDecimal("45.0000"),
                1000L
        ));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("1000.0000")));
        orderService.place(
                new PlaceOrderRequest("trader1", "XRP-INR", OrderSide.BUY, OrderType.MARKET, 2L, null),
                "order-trader1-xrp-buy-001"
        );

        var firstSnapshot = holdingRepository.findByUserIdAndSymbol("trader1", "XRP-INR").orElseThrow();
        var staleSnapshot = holdingRepository.findByUserIdAndSymbol("trader1", "XRP-INR").orElseThrow();

        firstSnapshot.add(1L, new BigDecimal("60.0000"));
        holdingRepository.saveAndFlush(firstSnapshot);

        staleSnapshot.add(1L, new BigDecimal("70.0000"));
        org.junit.jupiter.api.Assertions.assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () -> holdingRepository.saveAndFlush(staleSnapshot)
        );
    }

    @Test
    void staleOrderUpdateIsRejectedByOptimisticLocking() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        instrumentService.create(new CreateInstrumentRequest("DOT-INR", "Polkadot INR", AssetType.CRYPTO, "BINANCE"));
        marketDataService.update(new UpdateMarketPriceRequest(
                "DOT-INR",
                new BigDecimal("20.0000"),
                new BigDecimal("22.0000"),
                new BigDecimal("18.0000"),
                1000L
        ));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("1000.0000")));

        TradeOrder placedOrder = orderService.place(
                new PlaceOrderRequest("trader1", "DOT-INR", OrderSide.BUY, OrderType.LIMIT, 2L, new BigDecimal("15.0000")),
                "order-trader1-dot-001"
        );

        TradeOrder firstSnapshot = tradeOrderRepository.findById(placedOrder.getOrderId()).orElseThrow();
        TradeOrder staleSnapshot = tradeOrderRepository.findById(placedOrder.getOrderId()).orElseThrow();

        firstSnapshot.applyExecution(1L, new BigDecimal("14.0000"));
        tradeOrderRepository.saveAndFlush(firstSnapshot);

        staleSnapshot.cancel();
        org.junit.jupiter.api.Assertions.assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () -> tradeOrderRepository.saveAndFlush(staleSnapshot)
        );
    }

    @Test
    void outboxPublisherMarksPendingEventsAsPublished() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        walletService.deposit(new DepositFundsRequest("trader1", new BigDecimal("250.0000")));

        assertThat(outboxEventRepository.findAll())
                .allMatch(event -> event.getStatus() == OutboxEventStatus.PENDING);

        int publishedCount = outboxPublisher.publishPendingBatchNow();

        assertThat(publishedCount).isGreaterThan(0);
        assertThat(outboxEventRepository.findAll())
                .allMatch(event -> event.getStatus() == OutboxEventStatus.PUBLISHED)
                .allMatch(event -> event.getPublishedAt() != null)
                .allMatch(event -> event.getPublishAttempts() == 1);
    }
}
