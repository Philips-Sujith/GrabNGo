package com.grabngo.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "poll_votes",
    uniqueConstraints = @UniqueConstraint(columnNames = {"poll_id", "student_id"})
)
public class PollVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poll_id", nullable = false)
    private Poll poll;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "option_id", nullable = false)
    private PollOption option;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "voted_at", nullable = false, updatable = false)
    private LocalDateTime votedAt;

    public PollVote() {}

    @PrePersist
    void onVote() {
        if (votedAt == null) votedAt = LocalDateTime.now();
    }

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Poll getPoll() { return poll; }
    public void setPoll(Poll poll) { this.poll = poll; }
    public PollOption getOption() { return option; }
    public void setOption(PollOption option) { this.option = option; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public LocalDateTime getVotedAt() { return votedAt; }
    public void setVotedAt(LocalDateTime votedAt) { this.votedAt = votedAt; }

    public static class Builder {
        private final PollVote pv = new PollVote();
        public Builder poll(Poll v) { pv.poll = v; return this; }
        public Builder option(PollOption v) { pv.option = v; return this; }
        public Builder student(User v) { pv.student = v; return this; }
        public PollVote build() { return pv; }
    }
}
