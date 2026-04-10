package com.sunny.trading.api;

import com.sunny.trading.api.response.TradeNotificationResponse;
import com.sunny.trading.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<TradeNotificationResponse> listAll() {
        return notificationService.listAll().stream()
                .map(TradeNotificationResponse::from)
                .toList();
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public List<TradeNotificationResponse> listByUser(@PathVariable String userId) {
        return notificationService.listByUser(userId).stream()
                .map(TradeNotificationResponse::from)
                .toList();
    }

    @DeleteMapping("/{notificationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable UUID notificationId) {
        notificationService.delete(notificationId);
    }
}
