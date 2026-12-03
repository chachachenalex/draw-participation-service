package com.fdj.draw.consumer;

import com.fdj.draw.model.ParticipationEvent;
import io.quarkus.kafka.client.serialization.ObjectMapperSerializer;

/**
 * Jackson serializer for routing rejected ParticipationEvent records to the Dead Letter Queue.
 */
public class ParticipationEventSerializer extends ObjectMapperSerializer<ParticipationEvent> {
}
