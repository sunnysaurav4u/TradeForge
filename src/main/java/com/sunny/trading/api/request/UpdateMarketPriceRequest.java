package com.sunny.trading.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateMarketPriceRequest(
        @NotBlank String symbol,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal lastTradedPrice,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal dayHigh,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal dayLow,
        @Min(0) long volume
) {
}
