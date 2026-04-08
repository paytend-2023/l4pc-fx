package com.paytend.l4pc.fx.service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Thin wrapper around Spring ApplicationEventPublisher for FX domain events.
 * All FX services delegate here so event transport can be swapped
 * (e.g. to Kafka / SNS) without touching business logic.
 */
@Service
public class FxEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(FxEventPublisher.class);

    private final ApplicationEventPublisher publisher;

    public FxEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    /**
     * Publish any FxEvent subclass.
     */
    public void publish(FxEvent event) {
        log.info("[FxEvent] {} | eventId={} traceId={}",
                event.getEventName(), event.getEventId(), event.getTraceId());
        publisher.publishEvent(event);
    }
}
