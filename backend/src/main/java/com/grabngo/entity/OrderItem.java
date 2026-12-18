package com.grabngo.entity;

import com.grabngo.entity.enums.FoodCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CanteenOrder order;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "dish_id", nullable = false)
    private Dish dish;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "daily_menu_item_id")
    private DailyMenuItem dailyMenuItem;

    @Column(name = "dish_name_snapshot", nullable = false, length = 150)
    private String dishNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "category_snapshot", nullable = false, length = 20)
    private FoodCategory categorySnapshot;

    @Column(name = "unit_price_at_order", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceAtOrder;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineTotal;

    @PrePersist
    @PreUpdate
    protected void calculateLineTotal() {
        if (this.unitPriceAtOrder != null) {
            this.lineTotal = this.unitPriceAtOrder.multiply(BigDecimal.valueOf(this.quantity));
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public CanteenOrder getOrder() {
        return order;
    }

    public void setOrder(CanteenOrder order) {
        this.order = order;
    }

    public Dish getDish() {
        return dish;
    }

    public void setDish(Dish dish) {
        this.dish = dish;
    }

    public DailyMenuItem getDailyMenuItem() {
        return dailyMenuItem;
    }

    public void setDailyMenuItem(DailyMenuItem dailyMenuItem) {
        this.dailyMenuItem = dailyMenuItem;
    }

    public String getDishNameSnapshot() {
        return dishNameSnapshot;
    }

    public void setDishNameSnapshot(String dishNameSnapshot) {
        this.dishNameSnapshot = dishNameSnapshot;
    }

    public FoodCategory getCategorySnapshot() {
        return categorySnapshot;
    }

    public void setCategorySnapshot(FoodCategory categorySnapshot) {
        this.categorySnapshot = categorySnapshot;
    }

    public BigDecimal getUnitPriceAtOrder() {
        return unitPriceAtOrder;
    }

    public void setUnitPriceAtOrder(BigDecimal unitPriceAtOrder) {
        this.unitPriceAtOrder = unitPriceAtOrder;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public void setLineTotal(BigDecimal lineTotal) {
        this.lineTotal = lineTotal;
    }
}
