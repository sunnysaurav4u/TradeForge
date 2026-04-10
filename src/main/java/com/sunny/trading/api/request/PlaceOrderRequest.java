package com.sunny.trading.api.request;

import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.OrderType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PlaceOrderRequest(
        @NotBlank String userId,
        @NotBlank String symbol,
        @NotNull OrderSide side,
        @NotNull OrderType orderType,
        @Min(1) long quantity,
        BigDecimal limitPrice
) {
}
