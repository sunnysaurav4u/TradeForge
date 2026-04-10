package com.sunny.trading.api.request;

import com.sunny.trading.domain.AssetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateInstrumentRequest(
        @NotBlank String symbol,
        @NotBlank String name,
        @NotNull AssetType assetType,
        @NotBlank String exchange
) {
}
