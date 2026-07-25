package com.ironfuel.store.controller;

import com.ironfuel.store.model.Product;
import com.ironfuel.store.repo.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductRepository repo;

    public ProductController(ProductRepository repo) { this.repo = repo; }

    // ---- public ----
    @GetMapping("/products")
    public List<Product> list() { return repo.findAll(); }

    @GetMapping("/products/{id}")
    public Product one(@PathVariable String id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    // ---- admin (guarded by AdminAuthFilter on /api/admin/**) ----
    @PostMapping("/admin/products")
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@RequestBody Product p) {
        p.setId(null);           // let the DB generate it
        return repo.save(p);
    }

    @PutMapping("/admin/products/{id}")
    public Product update(@PathVariable String id, @RequestBody Product p) {
        if (!repo.existsById(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        p.setId(id);
        return repo.save(p);
    }

    @DeleteMapping("/admin/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { repo.deleteById(id); }
}
