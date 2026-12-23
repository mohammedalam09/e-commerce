package com.ecommerce.inventory.config;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(name = "app.saga.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class OrderSagaKafkaConfiguration {

	@Bean
	NewTopics inventorySagaTopics(
			@Value("${app.saga.commands-topic}") String commandsTopic,
			@Value("${app.saga.results-topic}") String resultsTopic,
			@Value("${app.saga.dead-letter-topic}") String deadLetterTopic) {
		return new NewTopics(
				TopicBuilder.name(commandsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(resultsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(deadLetterTopic).partitions(1).replicas(1).build());
	}

	@Bean
	DefaultErrorHandler inventorySagaErrorHandler(
			KafkaTemplate<Object, Object> kafkaTemplate,
			@Value("${app.saga.dead-letter-topic}") String deadLetterTopic) {
		var recoverer = new DeadLetterPublishingRecoverer(
				kafkaTemplate, (record, exception) -> new TopicPartition(deadLetterTopic, 0));
		return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 5L));
	}
}
