package com.ecommerce.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.ecommerce.notification.exception.NotificationDeliveryException;

@Service
public class SmsService {

    private final RestClient restClient;
    private final String accountSid;
    private final String authToken;
    private final String fromNumber;

    public SmsService(
            RestClient.Builder restClientBuilder,
            @Value("${notification.sms.twilio.account-sid:}") String accountSid,
            @Value("${notification.sms.twilio.auth-token:}") String authToken,
            @Value("${notification.sms.twilio.from-number:}") String fromNumber) {
        this.restClient = restClientBuilder.build();
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
    }

    public void send(String recipient, String body) {
        if (accountSid.isBlank() || authToken.isBlank() || fromNumber.isBlank()) {
            throw new NotificationDeliveryException("Twilio SMS sender is not configured");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", recipient);
        form.add("From", fromNumber);
        form.add("Body", body);
        try {
            restClient.post()
                    .uri("https://api.twilio.com/2010-04-01/Accounts/{accountSid}/Messages.json", accountSid)
                    .headers(headers -> headers.setBasicAuth(accountSid, authToken))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new NotificationDeliveryException("SMS delivery failed", exception);
        }
    }
}
