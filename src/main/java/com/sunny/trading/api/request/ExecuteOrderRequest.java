package com.sunny.trading.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ExecuteOrderRequest(
        @Min(1) long quantity,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal executionPrice
) {
}
