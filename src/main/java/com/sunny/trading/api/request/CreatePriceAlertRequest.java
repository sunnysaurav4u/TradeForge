package com.sunny.trading.api.request;

import com.sunny.trading.domain.AlertCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreatePriceAlertRequest(
        @NotBlank String userId,
        @NotBlank String symbol,
        @NotNull AlertCondition condition,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal triggerPrice
) {
}
