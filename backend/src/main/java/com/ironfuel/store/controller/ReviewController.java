package com.ironfuel.store.controller;

import com.ironfuel.store.model.Review;
import com.ironfuel.store.repo.OrderRepository;
import com.ironfuel.store.repo.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewRepository reviews;
    private final OrderRepository orders;

    public ReviewController(ReviewRepository reviews, OrderRepository orders) {
        this.reviews = reviews;
        this.orders = orders;
    }

    /** Public: everyone can read reviews for a product. */
    @GetMapping("/products/{productId}/reviews")
    public List<Review> list(@PathVariable String productId) {
        return reviews.findByProductIdOrderByCreatedAtDesc(productId);
    }

    /** Public: anyone who's actually ordered this product can review it — no login needed. */
    @PostMapping("/products/{productId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review create(@PathVariable String productId, @RequestBody ReviewRequest req) {
        if (req.rating < 1 || req.rating > 5)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be 1-5");
        if (req.customerName == null || req.customerName.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        if (req.phone == null || req.phone.trim().length() < 10)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid phone number is required");

        String phone = req.phone.trim();
        boolean purchased = orders.findByPhone(phone).stream()
                .flatMap(o -> o.getItems().stream())
                .anyMatch(it -> productId.equals(it.getProductId()));
        if (!purchased)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only customers who've ordered this product can review it.");
        if (reviews.existsByProductIdAndPhone(productId, phone))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You've already reviewed this product.");

        Review r = new Review();
        r.setProductId(productId);
        r.setCustomerName(req.customerName.trim());
        r.setPhone(phone);
        r.setRating(req.rating);
        r.setComment(req.comment == null ? null : req.comment.trim());
        return reviews.save(r);
    }

    /** Owner only: delete a review (guarded by the admin filter on /api/admin/**). */
    @DeleteMapping("/admin/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { reviews.deleteById(id); }

    public static class ReviewRequest {
        public String customerName;
        public int rating;
        public String comment;
        public String phone;
    }
}