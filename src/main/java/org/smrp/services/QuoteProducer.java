package org.smrp.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.smrp.controllers.kafka.models.Quote;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;


@Service
public class QuoteProducer {
    
    private static final Logger LOG = LoggerFactory.getLogger(QuoteProducer.class);
    private final KafkaTemplate<String, Quote> kafkaTemplate;

    public QuoteProducer(KafkaTemplate<String, Quote> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendMessage(Quote quote) {
        kafkaTemplate.send("quote-requests-sb", quote)
        .whenComplete((result, ex) -> {
            if (ex != null) {
                LOG.error("Failed to send Quote: " + quote + " - " + ex.getMessage());
            } else {
                LOG.info("Quote sent successfully, offset: " + result.getRecordMetadata().offset());
            }
        });
    }
}
