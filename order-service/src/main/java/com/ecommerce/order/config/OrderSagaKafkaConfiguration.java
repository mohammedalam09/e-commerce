package com.ecommerce.order.config;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class OrderSagaKafkaConfiguration {

	@Bean
	NewTopics orderSagaTopics(
			@Value("${app.saga.commands-topic}") String commandsTopic,
			@Value("${app.saga.results-topic}") String resultsTopic,
			@Value("${app.saga.events-topic}") String eventsTopic,
			@Value("${app.payment.commands-topic}") String paymentCommandsTopic,
			@Value("${app.payment.events-topic}") String paymentEventsTopic,
			@Value("${app.shipping.commands-topic}") String shippingCommandsTopic,
			@Value("${app.notification.events-topic}") String notificationEventsTopic,
			@Value("${app.saga.dead-letter-topic}") String deadLetterTopic) {
		return new NewTopics(
				TopicBuilder.name(commandsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(resultsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(eventsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(paymentCommandsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(paymentEventsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(shippingCommandsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(notificationEventsTopic).partitions(1).replicas(1).build(),
				TopicBuilder.name(deadLetterTopic).partitions(1).replicas(1).build());
	}

	@Bean
	DefaultErrorHandler orderSagaErrorHandler(
			KafkaTemplate<Object, Object> kafkaTemplate,
			@Value("${app.saga.dead-letter-topic}") String deadLetterTopic) {
		var recoverer = new DeadLetterPublishingRecoverer(
				kafkaTemplate, (record, exception) -> new TopicPartition(deadLetterTopic, 0));
		return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 5L));
	}
}
