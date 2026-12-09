package org.smrp.controllers.kafka;

import org.smrp.controllers.kafka.models.Quote;
import org.smrp.services.QuoteService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import reactor.core.publisher.Flux;


@Tag(name = "Kafka")
@SecurityRequirements({})
@RestController
@RequestMapping("/kafka")
public class QuoteController {
    
    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @GetMapping(value = "/quotes/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Quote> quotes() {
        return quoteService.getQuoteStream();
    }
}
