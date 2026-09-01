package com.ironfuel.store.controller;

import com.ironfuel.store.model.Review;
import com.ironfuel.store.repo.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewRepository repo;

    public ReviewController(ReviewRepository repo) { this.repo = repo; }

    /** Public: everyone can read reviews for a product. */
    @GetMapping("/products/{productId}/reviews")
    public List<Review> list(@PathVariable String productId) {
        return repo.findByProductIdOrderByCreatedAtDesc(productId);
    }

    /** Public: anyone can leave a review — no login needed. */
    @PostMapping("/products/{productId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review create(@PathVariable String productId, @RequestBody ReviewRequest req) {
        if (req.rating < 1 || req.rating > 5)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be 1-5");
        if (req.customerName == null || req.customerName.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        Review r = new Review();
        r.setProductId(productId);
        r.setCustomerName(req.customerName.trim());
        r.setRating(req.rating);
        r.setComment(req.comment == null ? null : req.comment.trim());
        return repo.save(r);
    }

    /** Owner only: delete a review (guarded by the admin filter on /api/admin/**). */
    @DeleteMapping("/admin/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { repo.deleteById(id); }

    public static class ReviewRequest {
        public String customerName;
        public int rating;
        public String comment;
    }
}