package com.ecommerce.product.cdc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;

public final class InventoryCdcValue {

	private InventoryCdcValue() {
	}

	public static UUID uuid(JsonNode row, String field) {
		return UUID.fromString(requiredText(row, field));
	}

	public static String nullableText(JsonNode row, String field) {
		JsonNode value = row.get(field);
		return value == null || value.isNull() ? null : value.asText();
	}

	public static String requiredText(JsonNode row, String field) {
		String value = nullableText(row, field);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("Inventory CDC row is missing " + field);
		}
		return value;
	}

	public static int integer(JsonNode row, String field) {
		JsonNode value = row.get(field);
		if (value == null || !value.canConvertToInt()) {
			throw new IllegalArgumentException("Inventory CDC row has invalid " + field);
		}
		return value.intValue();
	}

	public static BigDecimal decimal(JsonNode row, String field) {
		String value = requiredText(row, field);
		try {
			return new BigDecimal(value);
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Inventory CDC row has invalid " + field, exception);
		}
	}

	public static boolean bool(JsonNode row, String field) {
		JsonNode value = row.get(field);
		if (value == null || !value.isBoolean()) {
			throw new IllegalArgumentException("Inventory CDC row has invalid " + field);
		}
		return value.booleanValue();
	}

	public static Instant instant(JsonNode row, String field) {
		JsonNode value = row.get(field);
		if (value == null || value.isNull()) {
			throw new IllegalArgumentException("Inventory CDC row is missing " + field);
		}
		if (value.isNumber()) {
			return Instant.ofEpochMilli(value.longValue());
		}
		try {
			return Instant.parse(value.asText());
		} catch (RuntimeException exception) {
			throw new IllegalArgumentException("Inventory CDC row has invalid " + field, exception);
		}
	}
}
