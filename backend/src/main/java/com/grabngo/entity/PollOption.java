package com.grabngo.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "poll_options")
public class PollOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poll_id", nullable = false)
    private Poll poll;

    @Column(name = "dish_name", nullable = false, length = 150)
    private String dishName;

    @Column(length = 400)
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "vote_count", nullable = false)
    private Integer voteCount = 0;

    public PollOption() {}

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Poll getPoll() { return poll; }
    public void setPoll(Poll poll) { this.poll = poll; }
    public String getDishName() { return dishName; }
    public void setDishName(String dishName) { this.dishName = dishName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public Integer getVoteCount() { return voteCount; }
    public void setVoteCount(Integer voteCount) { this.voteCount = voteCount; }

    public static class Builder {
        private final PollOption o = new PollOption();
        public Builder poll(Poll v) { o.poll = v; return this; }
        public Builder dishName(String v) { o.dishName = v; return this; }
        public Builder description(String v) { o.description = v; return this; }
        public Builder imageUrl(String v) { o.imageUrl = v; return this; }
        public Builder voteCount(Integer v) { o.voteCount = v; return this; }
        public PollOption build() { return o; }
    }
}
