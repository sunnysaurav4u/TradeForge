package com.sunny.trading.api;

import com.sunny.trading.api.request.ExecuteOrderRequest;
import com.sunny.trading.api.request.PlaceOrderRequest;
import com.sunny.trading.api.response.TradeOrderResponse;
import com.sunny.trading.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or #request.userId() == authentication.name")
    public TradeOrderResponse place(
            @Valid @RequestBody PlaceOrderRequest request,
            @RequestHeader(name = "X-Idempotency-Key", required = false) String idempotencyKey
    ) {
        return TradeOrderResponse.from(orderService.place(request, idempotencyKey));
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public List<TradeOrderResponse> listByUser(@PathVariable String userId) {
        return orderService.listByUser(userId).stream()
                .map(TradeOrderResponse::from)
                .toList();
    }

    @PostMapping("/{orderId}/executions")
    @PreAuthorize("hasRole('ADMIN')")
    public TradeOrderResponse execute(
            @PathVariable UUID orderId,
            @Valid @RequestBody ExecuteOrderRequest request
    ) {
        return TradeOrderResponse.from(orderService.executeOpenOrder(orderId, request));
    }

    @DeleteMapping("/users/{userId}/{orderId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public TradeOrderResponse cancel(@PathVariable String userId, @PathVariable UUID orderId) {
        return TradeOrderResponse.from(orderService.cancel(userId, orderId));
    }
}
