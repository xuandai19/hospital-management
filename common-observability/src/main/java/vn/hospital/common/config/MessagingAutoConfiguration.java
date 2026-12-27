package vn.hospital.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.hospital.common.messaging.EventDispatcher;
import vn.hospital.common.messaging.OutboxPublisher;
import vn.hospital.common.messaging.OutboxRelay;
import vn.hospital.common.messaging.ProcessedEventStore;
import vn.hospital.common.messaging.Topology;

@AutoConfiguration(afterName = {
        "org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration",
        "org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration",
        "org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration"})
@ConditionalOnClass({RabbitTemplate.class, JdbcTemplate.class})
public class MessagingAutoConfiguration {

    @Bean
    public Declarables hospitalTopology() {
        return Topology.declarables();
    }

    @Bean
    public EventDispatcher eventDispatcher(ObjectMapper mapper) {
        return new EventDispatcher(mapper);
    }

    @Bean
    public ProcessedEventStore processedEventStore(JdbcTemplate jdbc) {
        return new ProcessedEventStore(jdbc);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    @ConditionalOnProperty(name = "hospital.outbox.enabled", havingValue = "true")
    static class Outbox {

        @Bean
        OutboxPublisher outboxPublisher(JdbcTemplate jdbc, ObjectMapper mapper) {
            return new OutboxPublisher(jdbc, mapper);
        }

        @Bean
        OutboxRelay outboxRelay(JdbcTemplate jdbc, RabbitTemplate rabbit, PlatformTransactionManager manager) {
            return new OutboxRelay(jdbc, rabbit, new TransactionTemplate(manager));
        }
    }
}
