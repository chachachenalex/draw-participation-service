package com.fdj.draw.consumer;

import com.fdj.draw.model.ParticipationEvent;
import io.quarkus.kafka.client.serialization.ObjectMapperDeserializer;

/**
 * Jackson deserializer for inbound ParticipationEvent Kafka payloads.
 */
public class ParticipationEventDeserializer extends ObjectMapperDeserializer<ParticipationEvent> {
    public ParticipationEventDeserializer() {
        super(ParticipationEvent.class);
    }
}
