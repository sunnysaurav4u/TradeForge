package com.sunny.trading.api;

import com.sunny.trading.api.request.CreatePriceAlertRequest;
import com.sunny.trading.api.response.PriceAlertResponse;
import com.sunny.trading.service.PriceAlertService;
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
@RequestMapping("/api/alerts")
public class PriceAlertController {
    private final PriceAlertService priceAlertService;

    public PriceAlertController(PriceAlertService priceAlertService) {
        this.priceAlertService = priceAlertService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or #request.userId() == authentication.name")
    public PriceAlertResponse create(@Valid @RequestBody CreatePriceAlertRequest request) {
        return PriceAlertResponse.from(priceAlertService.create(request));
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public List<PriceAlertResponse> listByUser(@PathVariable String userId) {
        return priceAlertService.listByUser(userId).stream()
                .map(PriceAlertResponse::from)
                .toList();
    }
}
