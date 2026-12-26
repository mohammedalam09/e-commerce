package com.ecommerce.shippingservice.entity;

public enum ShipmentStatus {
	SHIPMENT_CREATED, PICKUP_SCHEDULED, PICKED_UP, IN_TRANSIT,
	OUT_FOR_DELIVERY, DELIVERY_FAILED, DELIVERED, RETURNED, CANCELLED;

	public boolean canTransitionTo(ShipmentStatus next) {
		return switch (this) {
			case SHIPMENT_CREATED -> next == PICKUP_SCHEDULED || next == PICKED_UP;
			case PICKUP_SCHEDULED -> next == PICKED_UP;
			case PICKED_UP -> next == IN_TRANSIT;
			case IN_TRANSIT -> next == OUT_FOR_DELIVERY || next == RETURNED;
			case OUT_FOR_DELIVERY -> next == DELIVERED || next == DELIVERY_FAILED;
			case DELIVERY_FAILED -> next == OUT_FOR_DELIVERY || next == RETURNED;
			case DELIVERED, RETURNED, CANCELLED -> false;
		};
	}
}
