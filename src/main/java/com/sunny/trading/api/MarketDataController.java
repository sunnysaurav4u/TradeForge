package com.sunny.trading.api;

import com.sunny.trading.api.request.UpdateMarketPriceRequest;
import com.sunny.trading.api.response.MarketPriceResponse;
import com.sunny.trading.service.MarketDataService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/market-data")
public class MarketDataController {
    private final MarketDataService marketDataService;

    public MarketDataController(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @PostMapping("/prices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public MarketPriceResponse update(@Valid @RequestBody UpdateMarketPriceRequest request) {
        return MarketPriceResponse.from(marketDataService.update(request));
    }

    @GetMapping("/prices")
    public List<MarketPriceResponse> list() {
        return marketDataService.list().stream()
                .map(MarketPriceResponse::from)
                .toList();
    }

    @GetMapping("/prices/{symbol}")
    public MarketPriceResponse get(@PathVariable String symbol) {
        return MarketPriceResponse.from(marketDataService.get(symbol));
    }
}
