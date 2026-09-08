package com.ironfuel.store.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    private String category;

    @Column(nullable = false)
    private BigDecimal price = BigDecimal.ZERO;
    private BigDecimal mrp;   // original price; optional — when set and > price, storefront shows the discount

    @Column(length = 1000)
    private String imageUrl;
    // Extra media for the product popup: image URLs, .mp4/.webm video URLs, or YouTube links
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_gallery")
    @Column(name = "media_url", length = 500)
    private List<String> gallery = new ArrayList<>();
    @Column(length = 500)
    private String shortDesc;

    @Column(length = 4000)
    private String longDesc;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_macros", joinColumns = @JoinColumn(name = "product_id"))
    private List<Macro> macros = new ArrayList<>();

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean outOfStock = false;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_flavours")
    @Column(name = "flavour_name", length = 100)
    private List<String> flavours = new ArrayList<>();

    @Embeddable
    public static class Macro {
        private String label;
        @Column(name = "macro_value")
        private String value;

        public Macro() {}
        public Macro(String label, String value) { this.label = label; this.value = value; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
    }

    // getters / setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) {
        if (category == null || category.isBlank()) { this.category = null; return; }
        // Normalize: trim, collapse spaces, Title Case — so "  mass  gainer " and "MASS GAINER" both become "Mass Gainer"
        String[] parts = category.trim().replaceAll("\\s+", " ").toLowerCase().split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
        }
        this.category = sb.toString().trim();
    }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getMrp() { return mrp; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public List<String> getGallery() { return gallery; }
    public void setGallery(List<String> gallery) { this.gallery = gallery == null ? new ArrayList<>() : gallery; }
    public String getShortDesc() { return shortDesc; }
    public void setShortDesc(String shortDesc) { this.shortDesc = shortDesc; }
    public String getLongDesc() { return longDesc; }
    public void setLongDesc(String longDesc) { this.longDesc = longDesc; }
    public List<Macro> getMacros() { return macros; }
    public void setMacros(List<Macro> macros) { this.macros = macros; }
    public boolean isOutOfStock() { return outOfStock; }
    public void setOutOfStock(boolean outOfStock) { this.outOfStock = outOfStock; }
    public List<String> getFlavours() { return flavours; }
    public void setFlavours(List<String> flavours) { this.flavours = flavours == null ? new ArrayList<>() : flavours; }
}
