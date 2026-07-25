package com.ironfuel.store.controller;

import com.ironfuel.store.model.Product;
import com.ironfuel.store.repo.ProductRepository;
import com.ironfuel.store.service.CouponService;
import com.ironfuel.store.service.RazorpayService;
import com.ironfuel.store.service.WhatsAppService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class PaymentController {

    private final ProductRepository products;
    private final RazorpayService razorpay;
    private final CouponService couponService;
    private final WhatsAppService whatsApp;

    public PaymentController(ProductRepository products, RazorpayService razorpay,
                             CouponService couponService, WhatsAppService whatsApp) {
        this.products = products;
        this.razorpay = razorpay;
        this.couponService = couponService;
        this.whatsApp = whatsApp;
    }

    /** Storefront reads this on load to know whether to show the "Pay online" button. */
    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of(
                "razorpayEnabled", razorpay.isEnabled(),
                "razorpayKeyId", razorpay.getKeyId() == null ? "" : razorpay.getKeyId(),
                "whatsappAuto", whatsApp.isEnabled(),
                "whatsappNumber", whatsApp.getOwnerNumber()
        );
    }

    /** Create a Razorpay order for the current cart. Amount is computed from the DB. */
    @PostMapping("/payments/create-order")
    public Map<String, Object> createOrder(@RequestBody CartRequest req) {
        if (!razorpay.isEnabled())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Online payment is not enabled");

        BigDecimal total = BigDecimal.ZERO;
        for (CartRequest.Line line : req.items) {
            if (line.qty <= 0) continue;
            Product p = products.findById(line.productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown product"));
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(line.qty)));
        }
        if (total.signum() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");

        // Apply the coupon here too, or the amount charged wouldn't match the order.
        if (req.couponCode != null && !req.couponCode.isBlank()) {
            var c = couponService.require(req.couponCode, total);
            total = total.subtract(couponService.discountFor(c, total));
        }

        // Razorpay caps receipt at 40 characters.
        String receipt = "rcpt_" + UUID.randomUUID().toString().substring(0, 8);
        String rzpOrderId = razorpay.createOrder(total, receipt);
        return Map.of(
                "razorpayOrderId", rzpOrderId,
                "amount", total.multiply(BigDecimal.valueOf(100)).longValueExact(), // paise
                "currency", "INR",
                "keyId", razorpay.getKeyId()
        );
    }

    public static class CartRequest {
        public List<Line> items;
        public String couponCode;
        public static class Line {
            public String productId;
            public int qty;
        }
    }
}
