package com.ecommerce.product.cdc;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class CdcKafkaConfiguration {

	@Bean
	NewTopics cdcDeadLetterTopic(
			@Value("${app.cdc.dead-letter-topic}") String deadLetterTopic) {
		return new NewTopics(TopicBuilder.name(deadLetterTopic)
				.partitions(1)
				.replicas(1)
				.build());
	}

	@Bean
	DefaultErrorHandler cdcErrorHandler(
			KafkaTemplate<Object, Object> kafkaTemplate,
			@Value("${app.cdc.dead-letter-topic}") String deadLetterTopic) {
		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
				kafkaTemplate,
				(record, exception) -> new TopicPartition(deadLetterTopic, 0));
		return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 5L));
	}
}
