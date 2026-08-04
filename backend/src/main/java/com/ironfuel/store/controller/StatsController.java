package com.ironfuel.store.controller;

import com.ironfuel.store.model.OrderEntity;
import com.ironfuel.store.repo.OrderRepository;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import java.util.ArrayList;
import java.util.LinkedHashMap;

/** Sales totals for the owner dashboard. Day/month boundaries use IST. */
@RestController
@RequestMapping("/api")
public class StatsController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private final OrderRepository orders;

    public StatsController(OrderRepository orders) { this.orders = orders; }

    @GetMapping("/admin/stats")
    public Map<String, Object> stats() {
        ZonedDateTime now = ZonedDateTime.now(IST);
        Instant dayStart = now.toLocalDate().atStartOfDay(IST).toInstant();
        Instant monthStart = now.toLocalDate().withDayOfMonth(1).atStartOfDay(IST).toInstant();

        List<OrderEntity> all = orders.findAll();
        BigDecimal dayTotal = BigDecimal.ZERO, monthTotal = BigDecimal.ZERO;
        int dayCount = 0, monthCount = 0;
        for (OrderEntity o : all) {
            if (o.getCreatedAt() == null || o.getCreatedAt().isBefore(monthStart)) continue;
            monthTotal = monthTotal.add(o.getTotal());
            monthCount++;
            if (!o.getCreatedAt().isBefore(dayStart)) {
                dayTotal = dayTotal.add(o.getTotal());
                dayCount++;
            }
        }
        // per-coupon totals (trainer attribution): every order remembers its coupon code
        Map<String, BigDecimal> revByCode = new LinkedHashMap<>();
        Map<String, Integer> cntByCode = new LinkedHashMap<>();
        for (OrderEntity o : all) {
            if (o.getCouponCode() == null || o.getCouponCode().isBlank()) continue;
            String c = o.getCouponCode().toUpperCase();
            revByCode.merge(c, o.getTotal(), BigDecimal::add);
            cntByCode.merge(c, 1, Integer::sum);
        }
        List<Map<String, Object>> couponStats = new ArrayList<>();
        for (String c : revByCode.keySet()) {
            couponStats.add(Map.of("code", c, "orders", cntByCode.get(c), "revenue", revByCode.get(c)));
        }

        return Map.of(
                "todayTotal", dayTotal, "todayOrders", dayCount,
                "monthTotal", monthTotal, "monthOrders", monthCount,
                "couponStats", couponStats
        );
    }
}
