package com.sunny.trading.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class RequestMetadataService {
    public RequestMetadata current() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (!(requestAttributes instanceof ServletRequestAttributes servletRequestAttributes)) {
            return new RequestMetadata(null, null);
        }

        HttpServletRequest request = servletRequestAttributes.getRequest();
        return new RequestMetadata(resolveIpAddress(request), normalize(request.getHeader("User-Agent")));
    }

    @Nullable
    private String resolveIpAddress(HttpServletRequest request) {
        String forwardedFor = normalize(request.getHeader("X-Forwarded-For"));
        if (forwardedFor != null) {
            int separatorIndex = forwardedFor.indexOf(',');
            return separatorIndex >= 0 ? forwardedFor.substring(0, separatorIndex).trim() : forwardedFor;
        }
        return normalize(request.getRemoteAddr());
    }

    @Nullable
    private String normalize(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public record RequestMetadata(@Nullable String ipAddress, @Nullable String userAgent) {
    }
}
