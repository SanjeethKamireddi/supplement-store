package com.ironfuel.store.controller;

import com.ironfuel.store.repo.ReviewRepository;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReviewSummaryController {

    private final ReviewRepository repo;
    public ReviewSummaryController(ReviewRepository repo) { this.repo = repo; }

    /** Public: {productId: {avg, count}} for every product with at least one review. */
    @GetMapping("/reviews/summary")
    public Map<String, Object> summary() {
        Map<String, List<Integer>> byProduct = new LinkedHashMap<>();
        repo.findAll().forEach(r ->
                byProduct.computeIfAbsent(r.getProductId(), k -> new java.util.ArrayList<>()).add(r.getRating()));
        Map<String, Object> out = new LinkedHashMap<>();
        byProduct.forEach((pid, ratings) -> {
            double avg = ratings.stream().mapToInt(Integer::intValue).average().orElse(0);
            out.put(pid, Map.of("avg", Math.round(avg * 10) / 10.0, "count", ratings.size()));
        });
        return out;
    }
}