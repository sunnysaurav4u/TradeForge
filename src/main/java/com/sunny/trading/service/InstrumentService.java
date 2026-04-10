package com.sunny.trading.service;

import com.sunny.trading.api.request.CreateInstrumentRequest;
import com.sunny.trading.domain.Instrument;
import com.sunny.trading.repository.InstrumentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InstrumentService {
    private final InstrumentRepository instrumentRepository;

    public InstrumentService(InstrumentRepository instrumentRepository) {
        this.instrumentRepository = instrumentRepository;
    }

    public Instrument create(CreateInstrumentRequest request) {
        Instrument instrument = new Instrument(request.symbol(), request.name(), request.assetType(), request.exchange());
        return instrumentRepository.save(instrument);
    }

    public Instrument get(String symbol) {
        return instrumentRepository.findById(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Instrument not found: " + symbol));
    }

    public List<Instrument> list() {
        return instrumentRepository.findAll();
    }
}
