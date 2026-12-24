package com.ecommerce.product.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.exception.ProductNotFoundException;
import com.ecommerce.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {

	private final ProductRepository productRepository;

	public Page<ProductResponse> getAll(
			String brand, String color, String productSize, boolean availableOnly, Pageable pageable) {
		return productRepository.findFeed(
						blankToNull(brand), blankToNull(color), blankToNull(productSize), availableOnly, pageable)
				.map(ProductResponse::from);
	}

	public ProductResponse getById(UUID productId) {
		return productRepository.findByIdAndActiveTrue(productId)
				.map(ProductResponse::from)
				.orElseThrow(ProductNotFoundException::new);
	}

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
