package com.grabngo.entity;

import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.entity.enums.MenuAvailabilityStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_menu_items", uniqueConstraints = {
        @UniqueConstraint(name = "uk_daily_menu_dish", columnNames = {"daily_menu_id", "dish_id"})
}, indexes = {
        @Index(name = "idx_daily_menu_item_date", columnList = "menu_date")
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

    @Column(name = "dish_name", nullable = false, length = 150)
    private String dishName;

    @Column(length = 600)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FoodCategory category;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "initial_quantity", nullable = false)
    private int initialQuantity;

    @Column(name = "remaining_quantity", nullable = false)
    private int remainingQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 30)
    private MenuAvailabilityStatus availabilityStatus = MenuAvailabilityStatus.AVAILABLE;

    @Column(name = "menu_date", nullable = false)
    private LocalDate menuDate;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Enforces the business rule:
     * A dish whose remaining quantity reaches zero must NOT automatically become FINISHED;
     * it transitions to LOW_QUANTITY so students can keep ordering until admin marks FINISHED.
     */
    public void syncAvailabilityWithQuantity() {
        if (this.availabilityStatus == MenuAvailabilityStatus.FINISHED
                || this.availabilityStatus == MenuAvailabilityStatus.REMOVED) {
            return;
        }
        if (this.remainingQuantity <= 0) {
            this.remainingQuantity = 0;
            this.availabilityStatus = MenuAvailabilityStatus.LOW_QUANTITY;
        } else if (this.remainingQuantity <= 5) {
            this.availabilityStatus = MenuAvailabilityStatus.LOW_QUANTITY;
        } else {
            this.availabilityStatus = MenuAvailabilityStatus.AVAILABLE;
        }
    }

    public boolean isOrderableByStudent() {
        return this.availabilityStatus == MenuAvailabilityStatus.AVAILABLE
                || this.availabilityStatus == MenuAvailabilityStatus.LOW_QUANTITY;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DailyMenu getDailyMenu() {
        return dailyMenu;
    }

    public void setDailyMenu(DailyMenu dailyMenu) {
        this.dailyMenu = dailyMenu;
    }

    public Dish getDish() {
        return dish;
    }

    public void setDish(Dish dish) {
        this.dish = dish;
    }

    public String getDishName() {
        return dishName;
    }

    public void setDishName(String dishName) {
        this.dishName = dishName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public FoodCategory getCategory() {
        return category;
    }

    public void setCategory(FoodCategory category) {
        this.category = category;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getInitialQuantity() {
        return initialQuantity;
    }

    public void setInitialQuantity(int initialQuantity) {
        this.initialQuantity = initialQuantity;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public void setRemainingQuantity(int remainingQuantity) {
        this.remainingQuantity = Math.max(0, remainingQuantity);
    }

    public MenuAvailabilityStatus getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(MenuAvailabilityStatus availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public LocalDate getMenuDate() {
        return menuDate;
    }

    public void setMenuDate(LocalDate menuDate) {
        this.menuDate = menuDate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
