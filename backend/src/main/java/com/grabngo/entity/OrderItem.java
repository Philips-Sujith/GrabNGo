package com.grabngo.entity;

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
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dish_id", nullable = false)
    private Dish dish;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "daily_menu_item_id")
    private DailyMenuItem dailyMenuItem;

    @Column(name = "dish_name", nullable = false, length = 150)
    private String dishName;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    public OrderItem() {}

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public Dish getDish() { return dish; }
    public void setDish(Dish dish) { this.dish = dish; }
    public DailyMenuItem getDailyMenuItem() { return dailyMenuItem; }
    public void setDailyMenuItem(DailyMenuItem dailyMenuItem) { this.dailyMenuItem = dailyMenuItem; }
    public String getDishName() { return dishName; }
    public void setDishName(String dishName) { this.dishName = dishName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public static class Builder {
        private final OrderItem i = new OrderItem();
        public Builder order(Order v) { i.order = v; return this; }
        public Builder dish(Dish v) { i.dish = v; return this; }
        public Builder dailyMenuItem(DailyMenuItem v) { i.dailyMenuItem = v; return this; }
        public Builder dishName(String v) { i.dishName = v; return this; }
        public Builder unitPrice(BigDecimal v) { i.unitPrice = v; return this; }
        public Builder quantity(Integer v) { i.quantity = v; return this; }
        public Builder subtotal(BigDecimal v) { i.subtotal = v; return this; }
        public OrderItem build() { return i; }
    }
}
