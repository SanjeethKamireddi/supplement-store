package com.ironfuel.store.service;

import com.ironfuel.store.dto.CheckoutRequest;
import com.ironfuel.store.model.OrderEntity;
import com.ironfuel.store.model.Coupon;
import com.ironfuel.store.model.Product;
import com.ironfuel.store.repo.OrderRepository;
import com.ironfuel.store.repo.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

@Service
public class OrderService {

    private final ProductRepository products;
    private final OrderRepository orders;
    private final WhatsAppService whatsApp;
    private final RazorpayService razorpay;
    private final CouponService couponService;

    public OrderService(ProductRepository products, OrderRepository orders,
                        WhatsAppService whatsApp, RazorpayService razorpay,
                        CouponService couponService) {
        this.products = products;
        this.orders = orders;
        this.whatsApp = whatsApp;
        this.razorpay = razorpay;
        this.couponService = couponService;
    }

    @Transactional
    public OrderEntity place(CheckoutRequest req) {
        OrderEntity order = new OrderEntity();
        order.setCustomerName(req.customerName);
        order.setPhone(req.phone);
        order.setAddress(req.address);
        order.setCity(req.city);
        order.setPincode(req.pincode);
        order.setNote(req.note);

        BigDecimal total = BigDecimal.ZERO;
        for (CheckoutRequest.Line line : req.items) {
            if (line.qty <= 0) continue;
            Product p = products.findById(line.productId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Unknown product: " + line.productId));

            OrderEntity.OrderItem item = new OrderEntity.OrderItem();
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setUnitPrice(p.getPrice());      // price comes from DB, not the client
            item.setQty(line.qty);
            item.setFlavour(line.flavour);
            order.getItems().add(item);

            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(line.qty)));
        }

        if (order.getItems().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");

        // Coupon: re-validated here, so a tampered discount can't get through.
        BigDecimal discount = BigDecimal.ZERO;
        Coupon coupon = null;
        if (req.couponCode != null && !req.couponCode.isBlank()) {
            coupon = couponService.require(req.couponCode, total);
            discount = couponService.discountFor(coupon, total);
            order.setCouponCode(coupon.getCode());
            order.setDiscount(discount);
        }
        order.setTotal(total.subtract(discount));

        // Payment: if the client sent Razorpay details, verify the signature
        // before trusting it. Otherwise treat it as cash/UPI on delivery.
        boolean online = "ONLINE".equalsIgnoreCase(req.paymentMethod)
                || (req.razorpayPaymentId != null && !req.razorpayPaymentId.isBlank());
        if (online) {
            boolean ok = razorpay.verify(req.razorpayOrderId, req.razorpayPaymentId, req.razorpaySignature);
            if (!ok)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment verification failed");
            order.setPaymentMethod("ONLINE");
            order.setPaid(true);
            order.setRazorpayOrderId(req.razorpayOrderId);
            order.setRazorpayPaymentId(req.razorpayPaymentId);
        } else {
            order.setPaymentMethod("COD");
            order.setPaid(false);
        }

        OrderEntity saved = orders.save(order);

        // Notify the owner. If WhatsApp fails, the order still stands.
        try {
            whatsApp.notifyOwner(saved);
            saved.setWhatsappNotified(whatsApp.isEnabled());
            orders.save(saved);
        } catch (Exception ignored) {
            // logged inside WhatsAppService; notified flag stays false so it can be retried
        }
        if (coupon != null) couponService.markUsed(coupon);
        return saved;
    }
}
