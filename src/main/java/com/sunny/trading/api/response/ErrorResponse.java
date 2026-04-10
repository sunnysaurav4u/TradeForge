package com.sunny.trading.api.response;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        String path,
        String correlationId,
        String code,
        String message,
        Map<String, String> fieldErrors
) {
}
