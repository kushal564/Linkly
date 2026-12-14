package com.linkly.analytics;

import com.linkly.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsClickListener {

    private final AnalyticsService analyticsService;

    @Async("analyticsExecutor")
    @EventListener
    public void onClickTracked(ClickTrackedEvent event) {
        try {
            analyticsService.recordClick(event);
        } catch (Exception ex) {
            log.warn("Failed to persist click analytics for shortUrlId={}: {}", event.shortUrlId(), ex.getMessage());
        }
    }
}
