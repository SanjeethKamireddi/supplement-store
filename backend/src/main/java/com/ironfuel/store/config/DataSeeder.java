package com.ironfuel.store.config;

import com.ironfuel.store.model.Product;
import com.ironfuel.store.model.Product.Macro;
import com.ironfuel.store.repo.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seed(ProductRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.saveAll(List.of(
                p("Whey Protein — Rich Chocolate", "Protein", 2499,
                  "https://images.unsplash.com/photo-1593095948071-474c5cc2989d?w=600&q=80",
                  "24g protein per scoop. Fast-absorbing whey concentrate.",
                  "Cold-processed whey concentrate that mixes clean with no clumps. Built for post-workout recovery and daily protein targets.",
                  List.of(new Macro("Serving","32 g"), new Macro("Servings","30"),
                          new Macro("Protein","24 g"), new Macro("BCAAs","5.5 g"))),
                p("Creatine Monohydrate", "Creatine", 899,
                  "https://images.unsplash.com/photo-1579758629938-03607ccdbaba?w=600&q=80",
                  "Micronized 3g creatine. Unflavoured, dissolves fast.",
                  "Pure micronized creatine monohydrate — the most researched strength supplement there is. No fillers, no additives.",
                  List.of(new Macro("Serving","3 g"), new Macro("Servings","100"),
                          new Macro("Creatine","3 g"), new Macro("Additives","0 g"))),
                p("Pre-Workout — Citrus Blast", "Pre-Workout", 1599,
                  "https://images.unsplash.com/photo-1622485831129-b8d2e0f4a30f?w=600&q=80",
                  "Clean energy, focus and pump. 200mg caffeine.",
                  "A balanced pre-workout with caffeine, citrulline and beta-alanine for energy, blood flow and endurance without the crash.",
                  List.of(new Macro("Serving","12 g"), new Macro("Servings","25"),
                          new Macro("Caffeine","200 mg"), new Macro("Citrulline","6 g")))
            ));
        };
    }

    private static Product p(String name, String cat, double price, String img,
                             String shortD, String longD, List<Macro> macros) {
        Product p = new Product();
        p.setName(name); p.setCategory(cat); p.setPrice(BigDecimal.valueOf(price));
        p.setImageUrl(img); p.setShortDesc(shortD); p.setLongDesc(longD); p.setMacros(macros);
        return p;
    }
}
