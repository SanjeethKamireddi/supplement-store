package com.ironfuel.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** What the storefront sends when a customer places an order.
 *  Note: we never trust prices from the client — the server looks each
 *  product up and recomputes the total from the database. */
public class CheckoutRequest {

    @NotBlank public String customerName;
    @NotBlank public String phone;
    @NotBlank public String address;
    public String city;
    public String pincode;
    public String note;

    @NotEmpty public List<Line> items;

    // Payment. If these are present, it's an online (Razorpay) order and
    // the server verifies the signature before accepting it. If absent,
    // the order is treated as cash/UPI on delivery (COD).
    public String paymentMethod;          // "ONLINE" or "COD" (default)
    public String razorpayOrderId;
    public String razorpayPaymentId;
    public String razorpaySignature;

    // Coupon code the customer typed. Re-validated server-side.
    public String couponCode;

    public static class Line {
        @NotBlank public String productId;
        public int qty;
        public String flavour;
    }
}
