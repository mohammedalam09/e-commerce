package com.ecommerce.product;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.product.controller.ProductController;
import com.ecommerce.product.service.ProductService;

@WebMvcTest(ProductController.class)
class ProductApiIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@Test
	void publicFeedCanBeFiltered() throws Exception {
		when(productService.getAll(
				nullable(String.class),
				nullable(String.class),
				nullable(String.class),
				anyBoolean(),
				any(Pageable.class)))
				.thenReturn(Page.empty());

		mockMvc.perform(get("/api/products"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/products")
						.queryParam("brand", "Acme")
						.queryParam("color", "Blue")
						.queryParam("size", "M")
						.queryParam("availableOnly", "true"))
				.andExpect(status().isOk());
	}

	@Test
	void productServiceDoesNotExposeWriteOperations() throws Exception {
		mockMvc.perform(post("/api/products")
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed());
	}
}
