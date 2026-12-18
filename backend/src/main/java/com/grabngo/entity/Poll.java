package com.grabngo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "polls")
public class Poll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PollStatus status = PollStatus.ACTIVE;

    @Column(name = "show_results_after_vote", nullable = false)
    private Boolean showResultsAfterVote = true;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "closes_at")
    private LocalDateTime closesAt;

    @Column(name = "winning_option_id")
    private Long winningOptionId;

    @Column(name = "introduced_dish_id")
    private Long introducedDishId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_admin_id")
    private Admin createdByAdmin;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @OneToMany(mappedBy = "poll", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PollOption> options = new ArrayList<>();

    public Poll() {}

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (startTime == null) startTime = createdAt;
        if (status == null) status = Boolean.TRUE.equals(active) ? PollStatus.ACTIVE : PollStatus.DRAFT;
    }

    public boolean isOpen() {
        PollStatus effective = getEffectiveStatus();
        if (effective != PollStatus.ACTIVE) return false;
        return closesAt == null || LocalDateTime.now().isBefore(closesAt);
    }

    public PollStatus getEffectiveStatus() {
        if (status != null) return status;
        return Boolean.TRUE.equals(active) ? PollStatus.ACTIVE : PollStatus.CLOSED;
    }

    public void addOption(PollOption opt) {
        opt.setPoll(this);
        this.options.add(opt);
    }

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public PollStatus getStatus() { return getEffectiveStatus(); }
    public void setStatus(PollStatus status) {
        this.status = status;
        this.active = (status == PollStatus.ACTIVE);
    }
    public Boolean getShowResultsAfterVote() { return showResultsAfterVote; }
    public void setShowResultsAfterVote(Boolean showResultsAfterVote) { this.showResultsAfterVote = showResultsAfterVote; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getClosesAt() { return closesAt; }
    public void setClosesAt(LocalDateTime closesAt) { this.closesAt = closesAt; }
    public LocalDateTime getEndTime() { return closesAt; }
    public void setEndTime(LocalDateTime endTime) { this.closesAt = endTime; }
    public Long getWinningOptionId() { return winningOptionId; }
    public void setWinningOptionId(Long winningOptionId) { this.winningOptionId = winningOptionId; }
    public Long getIntroducedDishId() { return introducedDishId; }
    public void setIntroducedDishId(Long introducedDishId) { this.introducedDishId = introducedDishId; }
    public Admin getCreatedByAdmin() { return createdByAdmin; }
    public void setCreatedByAdmin(Admin createdByAdmin) { this.createdByAdmin = createdByAdmin; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public List<PollOption> getOptions() { return options; }
    public void setOptions(List<PollOption> options) { this.options = options; }

    public static class Builder {
        private final Poll p = new Poll();
        public Builder title(String v) { p.title = v; return this; }
        public Builder description(String v) { p.description = v; return this; }
        public Builder active(Boolean v) { p.active = v; p.status = Boolean.TRUE.equals(v) ? PollStatus.ACTIVE : PollStatus.DRAFT; return this; }
        public Builder status(PollStatus v) { p.setStatus(v); return this; }
        public Builder showResultsAfterVote(Boolean v) { p.showResultsAfterVote = v; return this; }
        public Builder startTime(LocalDateTime v) { p.startTime = v; return this; }
        public Builder closesAt(LocalDateTime v) { p.closesAt = v; return this; }
        public Poll build() { return p; }
    }
}
