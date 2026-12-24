package com.ecommerce.gateway.openapi;

import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiAggregatorTest {

	private final ObjectMapper objectMapper = JsonMapper.builder().build();
	private final OpenApiAggregator aggregator = new OpenApiAggregator(objectMapper);

	@Test
	void removesServiceTagsThatHaveNoOperations() throws Exception {
		ObjectNode document = parse("""
				{
				  "openapi":"3.0.1",
				  "info":{"title":"User API","version":"1"},
				  "tags":[{"name":"Unused"}],
				  "paths":{
				    "/profile":{
				      "get":{"responses":{"200":{"description":"ok"}}}
				    }
				  }
				}
				""");

		ObjectNode result = aggregator.aggregate(List.of(
				new OpenApiAggregator.ServiceSpec("user", "User Service", document)));

		assertThat(result.path("tags").size()).isEqualTo(1);
		assertThat(result.at("/tags/0/name").textValue()).isEqualTo("User Service");
		assertThat(result.at("/tags/0/description").textValue()).contains("User Service");
	}

	@Test
	void removesAllTagsWhenServiceHasNoOperations() throws Exception {
		ObjectNode document = parse("""
				{
				  "openapi":"3.0.1",
				  "info":{"title":"Empty API","version":"1"},
				  "tags":[{"name":"Unused"}],
				  "paths":{}
				}
				""");

		ObjectNode result = aggregator.aggregate(List.of(
				new OpenApiAggregator.ServiceSpec("user", "User Service", document)));

		assertThat(result.path("tags")).isEmpty();
	}

	private ObjectNode parse(String json) throws Exception {
		return (ObjectNode) objectMapper.readTree(json);
	}
}
