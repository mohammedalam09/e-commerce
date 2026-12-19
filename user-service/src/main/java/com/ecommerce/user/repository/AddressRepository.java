package com.ecommerce.user.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.user.entity.Address;

public interface AddressRepository extends JpaRepository<Address, UUID> {

	List<Address> findAllByUserIdOrderByDefaultAddressDescCreatedAtDesc(UUID userId);

	Optional<Address> findByIdAndUserId(UUID id, UUID userId);

	@Modifying(flushAutomatically = true)
	@Query("update Address address set address.defaultAddress = false "
			+ "where address.user.id = :userId and address.defaultAddress = true")
	void clearDefaultAddress(@Param("userId") UUID userId);
}
