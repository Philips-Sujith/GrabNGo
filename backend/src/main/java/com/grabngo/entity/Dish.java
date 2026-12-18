package com.grabngo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "dishes")
public class Dish {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DishCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DishAvailability availability = DishAvailability.AVAILABLE;

    @Column(name = "remaining_quantity")
    private Integer remainingQuantity;

    @Column(name = "default_daily_quantity")
    private Integer defaultDailyQuantity = 40;

    @Column
    private Boolean active = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Dish() {}

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (active == null) active = true;
        if (defaultDailyQuantity == null) defaultDailyQuantity = 40;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public DishCategory getCategory() { return category; }
    public void setCategory(DishCategory category) { this.category = category; }
    public DishAvailability getAvailability() { return availability; }
    public void setAvailability(DishAvailability availability) { this.availability = availability; }
    public Integer getRemainingQuantity() { return remainingQuantity; }
    public void setRemainingQuantity(Integer remainingQuantity) { this.remainingQuantity = remainingQuantity; }
    public int getDefaultDailyQuantity() { return defaultDailyQuantity != null ? defaultDailyQuantity : 40; }
    public void setDefaultDailyQuantity(int defaultDailyQuantity) { this.defaultDailyQuantity = defaultDailyQuantity; }
    public boolean isActive() { return active == null || active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static class Builder {
        private final Dish d = new Dish();
        public Builder name(String v) { d.name = v; return this; }
        public Builder description(String v) { d.description = v; return this; }
        public Builder price(BigDecimal v) { d.price = v; return this; }
        public Builder imageUrl(String v) { d.imageUrl = v; return this; }
        public Builder category(DishCategory v) { d.category = v; return this; }
        public Builder availability(DishAvailability v) { d.availability = v; return this; }
        public Builder remainingQuantity(Integer v) { d.remainingQuantity = v; return this; }
        public Builder defaultDailyQuantity(int v) { d.defaultDailyQuantity = v; return this; }
        public Builder active(boolean v) { d.active = v; return this; }
        public Dish build() { return d; }
    }
}
