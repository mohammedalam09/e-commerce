package com.ecommerce.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ecommerce.product.cdc.InventoryProductCdcListener;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

class InventoryProductCdcListenerTests {

	private static final UUID PRODUCT_ID =
			UUID.fromString("65aa69c0-906e-45bd-a90b-8773b3eaf01c");

	private final ProductRepository productRepository = mock(ProductRepository.class);
	private final InventoryProductCdcListener listener =
			new InventoryProductCdcListener(new ObjectMapper(), productRepository);

	@Test
	void projectsInventoryRowsIntoTheFeed() throws IOException {
		listener.consume("""
				{
				  "op": "c",
				  "after": {
				    "id": "%s",
				    "sku": "SKU-1",
				    "brand": "Acme",
				    "color": "Blue",
				    "size": "M",
				    "price": "12.50",
				    "currency": "USD",
				    "available_quantity": 4,
				    "active": true,
				    "created_at": "2026-01-01T10:00:00Z",
				    "updated_at": "2026-01-01T10:00:00Z"
				  }
				}
				""".formatted(PRODUCT_ID));

		var saved = org.mockito.ArgumentCaptor.forClass(Product.class);
		verify(productRepository).save(saved.capture());
		assertEquals(PRODUCT_ID, saved.getValue().getId());
		assertEquals(4, saved.getValue().getAvailableQuantity());
		assertEquals("Acme", saved.getValue().getBrand());
	}

	@Test
	void projectsSchemaWrappedInventoryEventsIntoTheFeed() throws IOException {
		listener.consume("""
				{
				  "schema": {"type": "struct"},
				  "payload": {
				    "op": "c",
				    "after": {
				      "id": "%s",
				      "sku": "SKU-1",
				      "brand": "Acme",
				      "color": "Blue",
				      "size": "M",
				      "price": "12.50",
				      "currency": "USD",
				      "available_quantity": 4,
				      "active": true,
				      "created_at": "2026-01-01T10:00:00Z",
				      "updated_at": "2026-01-01T10:00:00Z"
				    }
				  }
				}
				""".formatted(PRODUCT_ID));

		var saved = org.mockito.ArgumentCaptor.forClass(Product.class);
		verify(productRepository).save(saved.capture());
		assertEquals(PRODUCT_ID, saved.getValue().getId());
		assertEquals(4, saved.getValue().getAvailableQuantity());
	}

	@Test
	void removesInactiveProductsFromThePublicFeed() throws IOException {
		listener.consume("""
				{
				  "op": "u",
				  "after": {
				    "id": "%s",
				    "sku": "SKU-1",
				    "brand": null,
				    "color": null,
				    "size": null,
				    "price": "12.50",
				    "currency": "USD",
				    "available_quantity": 0,
				    "active": false,
				    "created_at": "2026-01-01T10:00:00Z",
				    "updated_at": "2026-01-01T10:00:00Z"
				  }
				}
				""".formatted(PRODUCT_ID));

		verify(productRepository).deleteById(PRODUCT_ID);
	}

	@Test
	void removesHardDeletedProductsFromThePublicFeed() throws IOException {
		listener.consume("""
				{
				  "op": "d",
				  "before": {"id": "%s"},
				  "after": null
				}
				""".formatted(PRODUCT_ID));

		verify(productRepository).deleteById(PRODUCT_ID);
	}

	@Test
	void removesSchemaWrappedHardDeletedProductsFromThePublicFeed() throws IOException {
		listener.consume("""
				{
				  "schema": {"type": "struct"},
				  "payload": {
				    "op": "d",
				    "before": {"id": "%s"},
				    "after": null
				  }
				}
				""".formatted(PRODUCT_ID));

		verify(productRepository).deleteById(PRODUCT_ID);
	}
}
