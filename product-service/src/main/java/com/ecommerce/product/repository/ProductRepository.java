package com.ecommerce.product.repository;

import java.util.UUID;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecommerce.product.entity.Product;

public interface ProductRepository extends MongoRepository<Product, UUID>, ProductFeedRepository {

	Optional<Product> findByIdAndActiveTrue(UUID id);
}
