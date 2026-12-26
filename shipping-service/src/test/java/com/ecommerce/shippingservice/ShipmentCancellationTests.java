package com.ecommerce.shippingservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ecommerce.shippingservice.entity.Shipment;
import com.ecommerce.shippingservice.entity.ShipmentStatus;

class ShipmentCancellationTests {
	@Test
	void createdShipmentCanBeCancelledIdempotently() {
		Shipment shipment = new Shipment(UUID.randomUUID(), UUID.randomUUID(), "Buyer",
				"1234567890", "1 Main Street", "Pune", "MH", "India", "411001");

		shipment.cancel();
		shipment.cancel();

		assertEquals(ShipmentStatus.CANCELLED, shipment.getStatus());
		assertThrows(IllegalStateException.class,
				() -> shipment.updateStatus(ShipmentStatus.PICKED_UP));
	}
}
