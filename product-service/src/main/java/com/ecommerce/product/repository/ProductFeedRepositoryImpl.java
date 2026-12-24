package com.ecommerce.product.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import com.ecommerce.product.entity.Product;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ProductFeedRepositoryImpl implements ProductFeedRepository {

	private final MongoTemplate mongoTemplate;

	@Override
	public Page<Product> findFeed(
			String brand, String color, String productSize, boolean availableOnly, Pageable pageable) {
		List<Criteria> filters = new ArrayList<>();
		filters.add(Criteria.where("active").is(true));
		addCaseInsensitiveFilter(filters, "brand", brand);
		addCaseInsensitiveFilter(filters, "color", color);
		addCaseInsensitiveFilter(filters, "size", productSize);
		if (availableOnly) {
			filters.add(Criteria.where("availableQuantity").gt(0));
		}

		Query query = new Query(new Criteria().andOperator(filters.toArray(Criteria[]::new)));
		long total = mongoTemplate.count(query, Product.class);
		List<Product> products = mongoTemplate.find(query.with(pageable), Product.class);
		return new PageImpl<>(products, pageable, total);
	}

	private void addCaseInsensitiveFilter(List<Criteria> filters, String field, String value) {
		if (value != null) {
			filters.add(Criteria.where(field).regex("^" + java.util.regex.Pattern.quote(value) + "$", "i"));
		}
	}
}
