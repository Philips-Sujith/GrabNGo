package com.grabngo.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "daily_order_sequences")
public class DailyOrderSequence {

    @Id
    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "last_sequence", nullable = false)
    private Integer lastSequence;

    public DailyOrderSequence() {}

    public DailyOrderSequence(LocalDate orderDate, Integer lastSequence) {
        this.orderDate = orderDate;
        this.lastSequence = lastSequence;
    }

    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public Integer getLastSequence() { return lastSequence; }
    public void setLastSequence(Integer lastSequence) { this.lastSequence = lastSequence; }
}
