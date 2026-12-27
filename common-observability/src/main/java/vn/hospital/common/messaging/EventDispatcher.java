package vn.hospital.common.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.function.Consumer;
import org.slf4j.MDC;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import vn.hospital.common.web.CorrelationIds;
import vn.hospital.common.web.Headers;

/** Giải mã bản tin và khôi phục correlationId vào MDC để truy vết xuyên qua hàng đợi. */
public class EventDispatcher {
    private final ObjectMapper mapper;

    public EventDispatcher(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public void dispatch(Message message, Consumer<EventEnvelope> handler) {
        EventEnvelope event;
        try {
            event = mapper.readValue(message.getBody(), EventEnvelope.class);
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("Bản tin không đúng định dạng", e);
        }
        MDC.put(Headers.MDC_CORRELATION_ID, CorrelationIds.sanitizeOrNew(event.correlationId()));
        try {
            handler.accept(event);
        } finally {
            MDC.remove(Headers.MDC_CORRELATION_ID);
        }
    }
}
