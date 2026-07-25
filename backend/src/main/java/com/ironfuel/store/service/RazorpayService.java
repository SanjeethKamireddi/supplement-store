package com.ironfuel.store.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Talks to Razorpay. Two jobs:
 *   1. createOrder(amount) — asks Razorpay to open a payment order, returns its id.
 *   2. verify(...)        — checks the signature Razorpay sends back after payment,
 *                            so a fake "I paid" call from the browser can't slip through.
 *
 * Everything is driven by env vars. If razorpay.enabled is false, the store
 * runs in cash-on-delivery mode and this service is never called.
 */
@Service
public class RazorpayService {

    @Value("${razorpay.enabled:false}") private boolean enabled;
    @Value("${razorpay.key-id:}")       private String keyId;
    @Value("${razorpay.key-secret:}")   private String keySecret;

    private final RestClient http = RestClient.create();

    public boolean isEnabled() { return enabled; }
    public String getKeyId()   { return keyId; }

    /** Create a Razorpay order for the given rupee amount. Returns the order id (order_...). */
    @SuppressWarnings("unchecked")
    public String createOrder(BigDecimal rupees, String receipt) {
        long paise = rupees.multiply(BigDecimal.valueOf(100)).longValueExact();
        String auth = Base64.getEncoder()
                .encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));

        Map<String, Object> resp = http.post()
                .uri("https://api.razorpay.com/v1/orders")
                .header("Authorization", "Basic " + auth)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", paise, "currency", "INR", "receipt", receipt))
                .retrieve()
                .body(Map.class);

        if (resp == null || resp.get("id") == null)
            throw new IllegalStateException("Razorpay did not return an order id");
        return (String) resp.get("id");
    }

    /** Verify the signature Razorpay returns to the browser after a successful payment. */
    public boolean verify(String orderId, String paymentId, String signature) {
        try {
            String payload = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString().equals(signature);
        } catch (Exception e) {
            return false;
        }
    }
}
