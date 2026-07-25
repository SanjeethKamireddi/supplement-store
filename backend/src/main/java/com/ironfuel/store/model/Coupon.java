package com.ironfuel.store.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "coupons")
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String code;                             // stored uppercase, e.g. GAINS10

    private String type = "PERCENT";                 // "PERCENT" or "FLAT"
    @Column(name = "discount_value")                 // "value" is reserved in H2
    private BigDecimal value = BigDecimal.ZERO;      // 10 = 10% or Rs.10
    private BigDecimal maxDiscount;                  // optional cap for PERCENT coupons
    private BigDecimal minOrder = BigDecimal.ZERO;   // minimum cart value to qualify
    private LocalDate expiresOn;                     // optional
    private Integer usageLimit;                      // optional total uses
    private int usedCount = 0;
    private boolean active = true;
    private boolean showOnBanner = true;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code == null ? null : code.trim().toUpperCase(); }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public BigDecimal getMaxDiscount() { return maxDiscount; }
    public void setMaxDiscount(BigDecimal maxDiscount) { this.maxDiscount = maxDiscount; }
    public BigDecimal getMinOrder() { return minOrder; }
    public void setMinOrder(BigDecimal minOrder) { this.minOrder = minOrder; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public void setExpiresOn(LocalDate expiresOn) { this.expiresOn = expiresOn; }
    public Integer getUsageLimit() { return usageLimit; }
    public void setUsageLimit(Integer usageLimit) { this.usageLimit = usageLimit; }
    public int getUsedCount() { return usedCount; }
    public void setUsedCount(int usedCount) { this.usedCount = usedCount; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isShowOnBanner() { return showOnBanner; }
    public void setShowOnBanner(boolean showOnBanner) { this.showOnBanner = showOnBanner; }
}
