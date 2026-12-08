package org.smrp.services;

import org.smrp.controllers.kafka.models.Quote;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.util.concurrent.Queues;


@Service
public class QuoteService {
    
    private final Sinks.Many<Quote> sink = Sinks.many().multicast().onBackpressureBuffer(Queues.SMALL_BUFFER_SIZE, false);

    public void emitQuote(Quote q) {
        sink.tryEmitNext(q);
    }
    
    public Flux<Quote> getQuoteStream() {
        return sink.asFlux();
    }
}
