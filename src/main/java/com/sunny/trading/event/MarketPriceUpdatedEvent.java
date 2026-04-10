package com.sunny.trading.event;

import com.sunny.trading.domain.MarketPrice;

public record MarketPriceUpdatedEvent(MarketPrice marketPrice) {
}
