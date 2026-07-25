package com.ironfuel.store.service;

import com.ironfuel.store.model.Coupon;
import com.ironfuel.store.repo.CouponRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * All coupon rules live here, server-side only. The browser can suggest a code
 * but never decides the discount.
 */
@Service
public class CouponService {

    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) { this.coupons = coupons; }

    /** Look up a coupon and check it's usable. Throws 400 with a readable reason if not. */
    public Coupon require(String code, BigDecimal cartTotal) {
        Coupon c = coupons.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> bad("That coupon code isn't valid"));
        if (!c.isActive()) throw bad("That coupon is no longer active");
        if (c.getExpiresOn() != null && c.getExpiresOn().isBefore(LocalDate.now()))
            throw bad("That coupon has expired");
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit())
            throw bad("That coupon has been fully used");
        if (c.getMinOrder() != null && cartTotal.compareTo(c.getMinOrder()) < 0)
            throw bad("Minimum order of Rs." + c.getMinOrder() + " needed for this coupon");
        return c;
    }

    /** Discount amount for a given cart total. Never exceeds the total. */
    public BigDecimal discountFor(Coupon c, BigDecimal cartTotal) {
        BigDecimal d;
        if ("FLAT".equalsIgnoreCase(c.getType())) {
            d = c.getValue();
        } else {
            d = cartTotal.multiply(c.getValue())
                         .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (c.getMaxDiscount() != null && d.compareTo(c.getMaxDiscount()) > 0)
                d = c.getMaxDiscount();
        }
        if (d.compareTo(cartTotal) > 0) d = cartTotal;
        return d.setScale(2, RoundingMode.HALF_UP);
    }

    public void markUsed(Coupon c) {
        c.setUsedCount(c.getUsedCount() + 1);
        coupons.save(c);
    }

    private ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }
}
