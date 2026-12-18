package com.grabngo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_menu_items", uniqueConstraints = {
        @UniqueConstraint(name = "uk_daily_menu_dish", columnNames = {"daily_menu_id", "dish_id"})
}, indexes = {
        @Index(name = "idx_daily_menu_date_status", columnList = "menu_date, availability_status")
})
public class DailyMenuItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "daily_menu_id", nullable = false)
    private DailyMenu dailyMenu;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "dish_id", nullable = false)
    private Dish dish;

    @Column(name = "menu_date", nullable = false)
    private LocalDate menuDate;

    @Column(name = "dish_name", nullable = false, length = 150)
    private String dishName;

    @Column(length = 600)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DishCategory category;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 20)
    private DishAvailability availabilityStatus = DishAvailability.AVAILABLE;

    @Column(name = "remaining_quantity", nullable = false)
    private int remainingQuantity = 40;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isOrderable() {
        return availabilityStatus != DishAvailability.FINISHED
                && availabilityStatus != DishAvailability.REMOVED;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public DailyMenu getDailyMenu() { return dailyMenu; }
    public void setDailyMenu(DailyMenu dailyMenu) { this.dailyMenu = dailyMenu; }
    public Dish getDish() { return dish; }
    public void setDish(Dish dish) { this.dish = dish; }
    public LocalDate getMenuDate() { return menuDate; }
    public void setMenuDate(LocalDate menuDate) { this.menuDate = menuDate; }
    public String getDishName() { return dishName; }
    public void setDishName(String dishName) { this.dishName = dishName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public DishCategory getCategory() { return category; }
    public void setCategory(DishCategory category) { this.category = category; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public DishAvailability getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(DishAvailability availabilityStatus) { this.availabilityStatus = availabilityStatus; }
    public int getRemainingQuantity() { return remainingQuantity; }
    public void setRemainingQuantity(int remainingQuantity) { this.remainingQuantity = remainingQuantity; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
