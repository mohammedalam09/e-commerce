package com.ecommerce.payment.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PaymentWebhookVerifierTest {

    @Test
    void acceptsValidSignatureAndRejectsTamperedPayload() throws Exception {
        String secret = "local-test-secret";
        byte[] payload = "{\"paymentId\":10}".getBytes(StandardCharsets.UTF_8);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(payload));
        PaymentWebhookVerifier verifier = new PaymentWebhookVerifier(secret);

        assertDoesNotThrow(() -> verifier.verify(payload, signature));
        assertThrows(ResponseStatusException.class,
                () -> verifier.verify("{\"paymentId\":11}".getBytes(StandardCharsets.UTF_8), signature));
    }

    @Test
    void rejectsWebhookVerificationWhenSecretIsNotConfigured() {
        PaymentWebhookVerifier verifier = new PaymentWebhookVerifier("");

        assertThrows(ResponseStatusException.class,
                () -> verifier.verify(new byte[0], "00"));
    }
}
