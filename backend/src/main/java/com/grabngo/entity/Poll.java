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

    @Column(name = "show_results_after_vote", nullable = false)
    private Boolean showResultsAfterVote = true;

    @Column(name = "closes_at")
    private LocalDateTime closesAt;

    @OneToMany(mappedBy = "poll", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PollOption> options = new ArrayList<>();

    public Poll() {}

    public boolean isOpen() {
        if (!Boolean.TRUE.equals(active)) return false;
        return closesAt == null || LocalDateTime.now().isBefore(closesAt);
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
    public Boolean getShowResultsAfterVote() { return showResultsAfterVote; }
    public void setShowResultsAfterVote(Boolean showResultsAfterVote) { this.showResultsAfterVote = showResultsAfterVote; }
    public LocalDateTime getClosesAt() { return closesAt; }
    public void setClosesAt(LocalDateTime closesAt) { this.closesAt = closesAt; }
    public List<PollOption> getOptions() { return options; }
    public void setOptions(List<PollOption> options) { this.options = options; }

    public static class Builder {
        private final Poll p = new Poll();
        public Builder title(String v) { p.title = v; return this; }
        public Builder description(String v) { p.description = v; return this; }
        public Builder active(Boolean v) { p.active = v; return this; }
        public Builder showResultsAfterVote(Boolean v) { p.showResultsAfterVote = v; return this; }
        public Builder closesAt(LocalDateTime v) { p.closesAt = v; return this; }
        public Poll build() { return p; }
    }
}
