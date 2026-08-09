package com.ajay.travelbooking.platform;

public interface OutboxWriter {

    void append(
            String eventType,
            int eventVersion,
            String aggregateType,
            String aggregateId,
            Object payload);
}
