package com.grabngo.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "daily_menus", uniqueConstraints = {
        @UniqueConstraint(name = "uk_daily_menu_date", columnNames = "menu_date")
})
public class DailyMenu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "menu_date", nullable = false, unique = true)
    private LocalDate menuDate;

    @Column(name = "reset_completed_at", nullable = false)
    private LocalDateTime resetCompletedAt;

    @OneToMany(mappedBy = "dailyMenu", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DailyMenuItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getMenuDate() { return menuDate; }
    public void setMenuDate(LocalDate menuDate) { this.menuDate = menuDate; }
    public LocalDateTime getResetCompletedAt() { return resetCompletedAt; }
    public void setResetCompletedAt(LocalDateTime resetCompletedAt) { this.resetCompletedAt = resetCompletedAt; }
    public List<DailyMenuItem> getItems() { return items; }
    public void setItems(List<DailyMenuItem> items) { this.items = items; }
}
