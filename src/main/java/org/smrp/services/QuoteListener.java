package org.smrp.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.smrp.controllers.kafka.models.Quote;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;


@Component
public class QuoteListener {

    private static final Logger LOG = LoggerFactory.getLogger(QuoteListener.class);
    private final QuoteService quoteService;

    public QuoteListener(QuoteService quoteService) {
        this.quoteService = quoteService;
    }
    
    @KafkaListener(topics = "quote-requests-sb", groupId = "quote-requests-sb")
    public void listen(Quote quote) {
        LOG.info("Got Quote - {} with UUID: {}", quote.getId(), quote);
        quoteService.emitQuote(quote);
    }
}
