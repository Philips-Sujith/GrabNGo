package com.grabngo.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(
    name = "time_slots",
    uniqueConstraints = @UniqueConstraint(columnNames = {"slot_date", "start_time", "end_time"})
)
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity = 50;

    @Column(name = "enrolled_count", nullable = false)
    private Integer enrolledCount = 0;

    @Column(name = "reserved_count", nullable = false)
    private Integer reservedCount = 0;

    @Column(nullable = false)
    private Boolean active = true;

    @Version
    private Long version;

    public TimeSlot() {}

    public static Builder builder() { return new Builder(); }

    public int getOccupiedCount() { return enrolledCount + reservedCount; }
    public int getRemainingCapacity() { return Math.max(0, maxCapacity - getOccupiedCount()); }
    public boolean isFull() { return getOccupiedCount() >= maxCapacity; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getSlotDate() { return slotDate; }
    public void setSlotDate(LocalDate slotDate) { this.slotDate = slotDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public Integer getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(Integer maxCapacity) { this.maxCapacity = maxCapacity; }
    public Integer getEnrolledCount() { return enrolledCount; }
    public void setEnrolledCount(Integer enrolledCount) { this.enrolledCount = enrolledCount; }
    public Integer getReservedCount() { return reservedCount; }
    public void setReservedCount(Integer reservedCount) { this.reservedCount = reservedCount; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public static class Builder {
        private final TimeSlot s = new TimeSlot();
        public Builder slotDate(LocalDate v) { s.slotDate = v; return this; }
        public Builder startTime(LocalTime v) { s.startTime = v; return this; }
        public Builder endTime(LocalTime v) { s.endTime = v; return this; }
        public Builder maxCapacity(Integer v) { s.maxCapacity = v; return this; }
        public Builder enrolledCount(Integer v) { s.enrolledCount = v; return this; }
        public Builder reservedCount(Integer v) { s.reservedCount = v; return this; }
        public Builder active(Boolean v) { s.active = v; return this; }
        public TimeSlot build() { return s; }
    }
}
