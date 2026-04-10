package com.sunny.trading.api;

import com.sunny.trading.api.response.HoldingResponse;
import com.sunny.trading.service.PortfolioService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {
    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/users/{userId}/holdings")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public List<HoldingResponse> holdings(@PathVariable String userId) {
        return portfolioService.listByUser(userId).stream()
                .map(HoldingResponse::from)
                .toList();
    }
}
