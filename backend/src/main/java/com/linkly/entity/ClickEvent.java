package com.linkly.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "click_events",
    indexes = {
        @Index(name = "idx_click_events_short_url_id", columnList = "short_url_id"),
        @Index(name = "idx_click_events_clicked_at", columnList = "clicked_at"),
        @Index(name = "idx_click_events_short_url_clicked_at", columnList = "short_url_id, clicked_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "short_url_id", nullable = false)
    private ShortUrl shortUrl;

    @Column(name = "short_url_id", insertable = false, updatable = false)
    private UUID shortUrlId;

    @Column(name = "clicked_at", nullable = false, updatable = false)
    private Instant clickedAt;

    @Column(name = "visitor_hash", nullable = false, length = 64)
    private String visitorHash;

    @Column(name = "device_type", nullable = false, length = 30)
    private String deviceType;

    @Column(nullable = false, length = 50)
    private String browser;

    @Column(name = "operating_system", nullable = false, length = 50)
    private String operatingSystem;

    @Column(nullable = false, length = 255)
    private String referrer;

    @Column(length = 100)
    private String country;

    @PrePersist
    protected void onCreate() {
        if (this.clickedAt == null) {
            this.clickedAt = Instant.now();
        }
    }
}
