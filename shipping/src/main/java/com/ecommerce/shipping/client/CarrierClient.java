package com.ecommerce.shipping.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.ecommerce.shipping.dto.CarrierCreateShipmentRequest;
import com.ecommerce.shipping.dto.CarrierShipmentResponse;

@Component
public class CarrierClient {

    private final RestClient restClient;
    private final String createPath;

    public CarrierClient(
            RestClient.Builder builder,
            @Value("${shipping.carrier.base-url}") String baseUrl,
            @Value("${shipping.carrier.create-path}") String createPath) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.createPath = createPath;
    }

    public CarrierShipmentResponse createShipment(CarrierCreateShipmentRequest request) {
        CarrierShipmentResponse response = restClient.post()
                .uri(createPath)
                .body(request)
                .retrieve()
                .body(CarrierShipmentResponse.class);
        if (response == null || response.trackingNumber() == null || response.trackingNumber().isBlank()) {
            throw new IllegalStateException("Courier returned an incomplete shipment response");
        }
        return response;
    }
}
