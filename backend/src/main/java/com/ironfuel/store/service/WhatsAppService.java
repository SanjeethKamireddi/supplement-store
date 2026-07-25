package com.ironfuel.store.service;

import com.ironfuel.store.model.OrderEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Sends the owner a WhatsApp message via the Meta WhatsApp Cloud API
 * every time an order is placed.
 *
 * IMPORTANT — business-initiated messages (the store messaging the owner,
 * who hasn't messaged the business number in the last 24h) MUST use an
 * approved TEMPLATE. Create a template in Meta Business Manager with a
 * single body variable, e.g.:
 *
 *     Name:  new_order
 *     Body:  New order received:\n\n{{1}}
 *
 * We pass the whole formatted order text as {{1}}.
 *
 * Everything here is driven by env vars (see application.yml). If
 * WHATSAPP_ENABLED is false, sends are skipped and just logged — handy
 * for local dev before Meta setup is done.
 */
@Service
public class WhatsAppService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppService.class);

    @Value("${whatsapp.enabled:false}")        private boolean enabled;
    @Value("${whatsapp.phone-number-id:}")     private String phoneNumberId;
    @Value("${whatsapp.access-token:}")        private String accessToken;
    @Value("${whatsapp.owner-number:}")        private String ownerNumber;   // digits only, incl. country code
    @Value("${whatsapp.template-name:new_order}") private String templateName;
    @Value("${whatsapp.language:en}")          private String language;
    @Value("${whatsapp.api-version:v21.0}")    private String apiVersion;

    private final RestClient http = RestClient.create();

    public boolean isEnabled() { return enabled; }

    public String getOwnerNumber() { return ownerNumber == null ? "" : ownerNumber.replaceAll("[^0-9]", ""); }

    public void notifyOwner(OrderEntity order) {
        String text = format(order);

        if (!enabled) {
            log.info("[WhatsApp disabled] Would notify {}:\n{}", ownerNumber, text);
            return;
        }

        String url = "https://graph.facebook.com/" + apiVersion + "/" + phoneNumberId + "/messages";

        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", ownerNumber,
                "type", "template",
                "template", Map.of(
                        "name", templateName,
                        "language", Map.of("code", language),
                        "components", List.of(Map.of(
                                "type", "body",
                                "parameters", List.of(Map.of("type", "text", "text", text))
                        ))
                )
        );

        try {
            http.post()
                .uri(url)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
            log.info("WhatsApp order notification sent for order {}", order.getId());
        } catch (Exception e) {
            // Never fail the order because the notification failed.
            log.error("WhatsApp notification failed for order {}: {}", order.getId(), e.getMessage());
            throw e; // caller decides; OrderService catches and records notified=false
        }
    }

    private String format(OrderEntity o) {
        StringBuilder sb = new StringBuilder();
        for (OrderEntity.OrderItem it : o.getItems()) {
            sb.append("- ").append(it.getQty()).append(" x ").append(it.getProductName())
              .append("  Rs.").append(it.getUnitPrice().multiply(java.math.BigDecimal.valueOf(it.getQty())))
              .append("\n");
        }
        if (o.getDiscount() != null && o.getDiscount().signum() > 0)
            sb.append("\nCoupon ").append(o.getCouponCode()).append(": -Rs.").append(o.getDiscount());
        sb.append("\nTotal: Rs.").append(o.getTotal());
        sb.append("  [").append(o.isPaid() ? "PAID ONLINE" : "Pay on delivery").append("]\n\n");
        sb.append("Customer: ").append(o.getCustomerName()).append(" (").append(o.getPhone()).append(")\n");
        sb.append("Deliver to: ").append(o.getAddress());
        if (o.getCity() != null)    sb.append(", ").append(o.getCity());
        if (o.getPincode() != null) sb.append(" - ").append(o.getPincode());
        if (o.getNote() != null && !o.getNote().isBlank()) sb.append("\nNote: ").append(o.getNote());
        return sb.toString();
    }
}
