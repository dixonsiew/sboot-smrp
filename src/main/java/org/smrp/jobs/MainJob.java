package org.smrp.jobs;

import java.util.Random;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.smrp.controllers.kafka.models.Quote;
import org.smrp.services.QuoteProducer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MainJob {

    private static final Logger LOG = LoggerFactory.getLogger(MainJob.class);
    private final QuoteProducer quoteProducer;
    private final Random random = new Random();
    
    public MainJob(QuoteProducer quoteProducer) {
        this.quoteProducer = quoteProducer;
    }
    
    @Scheduled(fixedRate = 10000)
    public void runAexecuteEveryTenSecondstFixedRate() {
        UUID uuid = UUID.randomUUID();
        LOG.info("Sending quote request with UUID: {}", uuid);
        Quote o = new Quote(uuid.toString(), random.nextInt(100));
        quoteProducer.sendMessage(o);
    }
}
