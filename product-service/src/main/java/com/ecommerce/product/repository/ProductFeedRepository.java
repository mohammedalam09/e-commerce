package com.ecommerce.product.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.ecommerce.product.entity.Product;

public interface ProductFeedRepository {

	Page<Product> findFeed(
			String brand, String color, String productSize, boolean availableOnly, Pageable pageable);
}
