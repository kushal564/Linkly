package com.linkly.repository;

import com.linkly.entity.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ClickEventRepository extends JpaRepository<ClickEvent, UUID> {

    interface DimensionCount {
        String getLabel();
        long getCount();
    }

    interface DailyTimelineAggregate {
        LocalDate getDay();
        long getClicks();
        long getUniqueVisitors();
    }

    long countByShortUrlId(UUID shortUrlId);

    @Query("SELECT COUNT(DISTINCT c.visitorHash) FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId")
    long countDistinctVisitorsByShortUrlId(@Param("shortUrlId") UUID shortUrlId);

    @Query("SELECT COUNT(DISTINCT c.visitorHash) FROM ClickEvent c JOIN c.shortUrl s WHERE s.userId = :userId")
    long countDistinctVisitorsByUserId(@Param("userId") UUID userId);

    @Query("SELECT c.deviceType AS label, COUNT(c) AS count FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId GROUP BY c.deviceType ORDER BY COUNT(c) DESC")
    List<DimensionCount> countDevicesByShortUrlId(@Param("shortUrlId") UUID shortUrlId);

    @Query("SELECT c.browser AS label, COUNT(c) AS count FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId GROUP BY c.browser ORDER BY COUNT(c) DESC")
    List<DimensionCount> countBrowsersByShortUrlId(@Param("shortUrlId") UUID shortUrlId);

    @Query("SELECT c.operatingSystem AS label, COUNT(c) AS count FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId GROUP BY c.operatingSystem ORDER BY COUNT(c) DESC")
    List<DimensionCount> countOperatingSystemsByShortUrlId(@Param("shortUrlId") UUID shortUrlId);

    @Query("SELECT c.referrer AS label, COUNT(c) AS count FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId GROUP BY c.referrer ORDER BY COUNT(c) DESC")
    List<DimensionCount> countReferrersByShortUrlId(@Param("shortUrlId") UUID shortUrlId);

    @Query("SELECT COALESCE(c.country, 'Unknown') AS label, COUNT(c) AS count FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId GROUP BY c.country ORDER BY COUNT(c) DESC")
    List<DimensionCount> countCountriesByShortUrlId(@Param("shortUrlId") UUID shortUrlId);

    @Query("SELECT c.deviceType AS label, COUNT(c) AS count FROM ClickEvent c JOIN c.shortUrl s WHERE s.userId = :userId GROUP BY c.deviceType ORDER BY COUNT(c) DESC")
    List<DimensionCount> countDevicesByUserId(@Param("userId") UUID userId);

    @Query("SELECT c.browser AS label, COUNT(c) AS count FROM ClickEvent c JOIN c.shortUrl s WHERE s.userId = :userId GROUP BY c.browser ORDER BY COUNT(c) DESC")
    List<DimensionCount> countBrowsersByUserId(@Param("userId") UUID userId);

    @Query("SELECT c.referrer AS label, COUNT(c) AS count FROM ClickEvent c JOIN c.shortUrl s WHERE s.userId = :userId GROUP BY c.referrer ORDER BY COUNT(c) DESC")
    List<DimensionCount> countReferrersByUserId(@Param("userId") UUID userId);

    @Query("""
        SELECT CAST(c.clickedAt AS LocalDate) AS day,
               COUNT(c) AS clicks,
               COUNT(DISTINCT c.visitorHash) AS uniqueVisitors
        FROM ClickEvent c
        WHERE c.shortUrlId = :shortUrlId
          AND c.clickedAt BETWEEN :start AND :end
        GROUP BY CAST(c.clickedAt AS LocalDate)
        ORDER BY CAST(c.clickedAt AS LocalDate) ASC
        """)
    List<DailyTimelineAggregate> aggregateDailyTimelineByShortUrlId(
            @Param("shortUrlId") UUID shortUrlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
        SELECT CAST(c.clickedAt AS LocalDate) AS day,
               COUNT(c) AS clicks,
               COUNT(DISTINCT c.visitorHash) AS uniqueVisitors
        FROM ClickEvent c
        JOIN c.shortUrl s
        WHERE s.userId = :userId
          AND c.clickedAt BETWEEN :start AND :end
        GROUP BY CAST(c.clickedAt AS LocalDate)
        ORDER BY CAST(c.clickedAt AS LocalDate) ASC
        """)
    List<DailyTimelineAggregate> aggregateDailyTimelineByUserId(
            @Param("userId") UUID userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    long countByClickedAtAfter(Instant after);

    @Modifying
    @Query("DELETE FROM ClickEvent c WHERE c.shortUrlId = :shortUrlId")
    void deleteByShortUrlId(@Param("shortUrlId") UUID shortUrlId);
}
