package com.ironfuel.store.controller;

import com.ironfuel.store.dto.CheckoutRequest;
import com.ironfuel.store.model.OrderEntity;
import com.ironfuel.store.repo.OrderRepository;
import com.ironfuel.store.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;
    private final OrderRepository orders;

    public OrderController(OrderService orderService, OrderRepository orders) {
        this.orderService = orderService;
        this.orders = orders;
    }

    // ---- public: customer places an order ----
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderEntity place(@Valid @RequestBody CheckoutRequest req) {
        return orderService.place(req);
    }

    // ---- admin: owner reviews orders ----
    @GetMapping("/admin/orders")
    public List<OrderEntity> all() {
        return orders.findAllByOrderByCreatedAtDesc();
    }

    private static final Set<String> STATUSES = Set.of("NEW", "IN_PROGRESS", "DELIVERED");

    /** Owner moves an order along: NEW -> IN_PROGRESS -> DELIVERED. */
    @PatchMapping("/admin/orders/{id}/status")
    public OrderEntity setStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null || !STATUSES.contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be one of " + STATUSES);
        OrderEntity o = orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        o.setStatus(status);
        return orders.save(o);
    }
}
