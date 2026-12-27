package vn.hospital.common.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.logging.structured.StructuredLogFormatter;
import org.springframework.core.env.Environment;

/** Log JSON một dòng với đúng các trường đề cương yêu cầu: timestamp, service, level, correlationId, message. */
public class HospitalLogFormatter implements StructuredLogFormatter<ILoggingEvent> {
    private final ObjectMapper mapper = new ObjectMapper();
    private final String service;

    public HospitalLogFormatter(Environment environment) {
        this.service = environment.getProperty("spring.application.name", "unknown");
    }

    @Override
    public String format(ILoggingEvent event) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("timestamp", event.getInstant().toString());
        line.put("service", service);
        line.put("level", event.getLevel().toString());
        line.put("correlationId", event.getMDCPropertyMap().getOrDefault("correlationId", ""));
        line.put("logger", event.getLoggerName());
        line.put("thread", event.getThreadName());
        line.put("message", event.getFormattedMessage());
        if (event.getThrowableProxy() != null) {
            line.put("stackTrace", ThrowableProxyUtil.asString(event.getThrowableProxy()));
        }
        try {
            return mapper.writeValueAsString(line) + "\n";
        } catch (JsonProcessingException e) {
            return "{\"service\":\"" + service + "\",\"level\":\"ERROR\",\"message\":\"log serialization failed\"}\n";
        }
    }
}
