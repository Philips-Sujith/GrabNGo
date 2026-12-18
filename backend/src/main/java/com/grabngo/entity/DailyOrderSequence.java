package com.grabngo.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * Concurrency-safe per-day sequence counter for generating unique daily order IDs
 * even when multiple orders are created simultaneously.
 */
@Entity
@Table(name = "daily_order_sequences")
public class DailyOrderSequence {

    @Id
    @Column(name = "seq_date", nullable = false)
    private LocalDate seqDate;

    @Column(name = "last_number", nullable = false)
    private long lastNumber = 0;

    public DailyOrderSequence() {
    }

    public DailyOrderSequence(LocalDate seqDate, long lastNumber) {
        this.seqDate = seqDate;
        this.lastNumber = lastNumber;
    }

    public LocalDate getSeqDate() {
        return seqDate;
    }

    public void setSeqDate(LocalDate seqDate) {
        this.seqDate = seqDate;
    }

    public long getLastNumber() {
        return lastNumber;
    }

    public void setLastNumber(long lastNumber) {
        this.lastNumber = lastNumber;
    }
}
