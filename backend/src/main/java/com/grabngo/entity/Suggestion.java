package com.grabngo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "suggestions")
public class Suggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SuggestionCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_dish_id")
    private Dish relatedDish;

    @Column(name = "related_dish_name", length = 150)
    private String relatedDishName;

    @Column(nullable = false, length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SuggestionStatus status = SuggestionStatus.SUBMITTED;

    @Column(name = "admin_remarks", length = 1000)
    private String adminRemarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    public Suggestion() {}

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null) status = SuggestionStatus.SUBMITTED;
    }

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public SuggestionCategory getCategory() { return category; }
    public void setCategory(SuggestionCategory category) { this.category = category; }
    public Dish getRelatedDish() { return relatedDish; }
    public void setRelatedDish(Dish relatedDish) { this.relatedDish = relatedDish; }
    public String getRelatedDishName() { return relatedDishName; }
    public void setRelatedDishName(String relatedDishName) { this.relatedDishName = relatedDishName; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public SuggestionStatus getStatus() { return status; }
    public void setStatus(SuggestionStatus status) { this.status = status; }
    public String getAdminRemarks() { return adminRemarks; }
    public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public static class Builder {
        private final Suggestion s = new Suggestion();
        public Builder student(User v) { s.student = v; return this; }
        public Builder category(SuggestionCategory v) { s.category = v; return this; }
        public Builder relatedDish(Dish v) { s.relatedDish = v; return this; }
        public Builder relatedDishName(String v) { s.relatedDishName = v; return this; }
        public Builder message(String v) { s.message = v; return this; }
        public Builder status(SuggestionStatus v) { s.status = v; return this; }
        public Suggestion build() { return s; }
    }
}
