package com.sunny.trading.api;

import com.sunny.trading.api.request.CreateInstrumentRequest;
import com.sunny.trading.api.response.InstrumentResponse;
import com.sunny.trading.service.InstrumentService;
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
@RequestMapping("/api/instruments")
public class InstrumentController {
    private final InstrumentService instrumentService;

    public InstrumentController(InstrumentService instrumentService) {
        this.instrumentService = instrumentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public InstrumentResponse create(@Valid @RequestBody CreateInstrumentRequest request) {
        return InstrumentResponse.from(instrumentService.create(request));
    }

    @GetMapping
    public List<InstrumentResponse> list() {
        return instrumentService.list().stream()
                .map(InstrumentResponse::from)
                .toList();
    }

    @GetMapping("/{symbol}")
    public InstrumentResponse get(@PathVariable String symbol) {
        return InstrumentResponse.from(instrumentService.get(symbol));
    }
}
