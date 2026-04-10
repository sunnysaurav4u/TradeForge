package com.sunny.trading.api.response;

import com.sunny.trading.domain.AssetType;
import com.sunny.trading.domain.Instrument;

public record InstrumentResponse(
        String symbol,
        String name,
        AssetType assetType,
        String exchange
) {
    public static InstrumentResponse from(Instrument instrument) {
        return new InstrumentResponse(
                instrument.getSymbol(),
                instrument.getName(),
                instrument.getAssetType(),
                instrument.getExchange()
        );
    }
}
