package com.ironfuel.store.controller;

import com.ironfuel.store.model.Coupon;
import com.ironfuel.store.model.Product;
import com.ironfuel.store.repo.CouponRepository;
import com.ironfuel.store.repo.ProductRepository;
import com.ironfuel.store.service.CouponService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class CouponController {

    private final CouponRepository repo;
    private final CouponService couponService;
    private final ProductRepository products;

    public CouponController(CouponRepository repo, CouponService couponService, ProductRepository products) {
        this.repo = repo;
        this.couponService = couponService;
        this.products = products;
    }

    /** Customer checks a code against their cart. Cart total is recomputed from the DB. */
    @PostMapping("/coupons/validate")
    public Map<String, Object> validate(@RequestBody ValidateRequest req) {
        BigDecimal total = BigDecimal.ZERO;
        for (ValidateRequest.Line line : req.items) {
            if (line.qty <= 0) continue;
            Product p = products.findById(line.productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown product"));
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(line.qty)));
        }
        Coupon c = couponService.require(req.code, total);
        BigDecimal discount = couponService.discountFor(c, total);
        return Map.of(
                "code", c.getCode(),
                "discount", discount,
                "total", total.subtract(discount)
        );
    }

    /** Public: live coupons worth advertising on the storefront. */
    @GetMapping("/coupons/active")
    public List<Map<String, Object>> active() {
        return repo.findAll().stream()
                .filter(Coupon::isActive)
                .filter(Coupon::isShowOnBanner)
                .filter(c -> c.getExpiresOn() == null || !c.getExpiresOn().isBefore(LocalDate.now()))
                .filter(c -> c.getUsageLimit() == null || c.getUsedCount() < c.getUsageLimit())
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("code", c.getCode());
                    m.put("type", c.getType());
                    m.put("value", c.getValue());
                    m.put("minOrder", c.getMinOrder());
                    return m;
                })
                .collect(java.util.stream.Collectors.toList());
    }

    // ---- owner only (guarded by the filter on /api/admin/**) ----
    @GetMapping("/admin/coupons")
    public List<Coupon> list() { return repo.findAll(); }

    @PostMapping("/admin/coupons")
    @ResponseStatus(HttpStatus.CREATED)
    public Coupon create(@RequestBody Coupon c) {
        c.setId(null);
        repo.findByCodeIgnoreCase(c.getCode()).ifPresent(x -> {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That code already exists");
        });
        return repo.save(c);
    }

    @PutMapping("/admin/coupons/{id}")
    public Coupon update(@PathVariable String id, @RequestBody Coupon c) {
        if (!repo.existsById(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found");
        c.setId(id);
        return repo.save(c);
    }

    @DeleteMapping("/admin/coupons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { repo.deleteById(id); }

    public static class ValidateRequest {
        public String code;
        public List<Line> items;
        public static class Line { public String productId; public int qty; }
    }
}
