package com.linkly.repository;

import com.linkly.entity.ShortUrl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, UUID> {

    Optional<ShortUrl> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    @Modifying
    @Query("UPDATE ShortUrl s SET s.clickCount = s.clickCount + 1 WHERE s.id = :id")
    void incrementClickCount(@Param("id") UUID id);

    @Query("""
        SELECT s FROM ShortUrl s
        WHERE s.userId = :userId
          AND (:search IS NULL OR :search = ''
               OR LOWER(s.shortCode) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.originalUrl) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(s.title, '')) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:status IS NULL OR :status = 'ALL'
               OR (:status = 'ACTIVE' AND s.active = true AND (s.expiresAt IS NULL OR s.expiresAt > :now))
               OR (:status = 'INACTIVE' AND s.active = false)
               OR (:status = 'EXPIRED' AND s.expiresAt IS NOT NULL AND s.expiresAt <= :now))
        """)
    Page<ShortUrl> findUserUrlsFiltered(
            @Param("userId") UUID userId,
            @Param("search") String search,
            @Param("status") String status,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Query("""
        SELECT s FROM ShortUrl s
        LEFT JOIN FETCH s.user u
        WHERE (:search IS NULL OR :search = ''
               OR LOWER(s.shortCode) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.originalUrl) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(s.title, '')) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:status IS NULL OR :status = 'ALL'
               OR (:status = 'ACTIVE' AND s.active = true AND (s.expiresAt IS NULL OR s.expiresAt > :now))
               OR (:status = 'INACTIVE' AND s.active = false)
               OR (:status = 'EXPIRED' AND s.expiresAt IS NOT NULL AND s.expiresAt <= :now))
        """)
    Page<ShortUrl> findAdminUrlsFiltered(
            @Param("search") String search,
            @Param("status") String status,
            @Param("now") Instant now,
            Pageable pageable
    );

    long countByUserId(UUID userId);

    @Query("SELECT COALESCE(SUM(s.clickCount), 0) FROM ShortUrl s WHERE s.userId = :userId")
    long sumClickCountByUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(s) FROM ShortUrl s WHERE s.userId = :userId AND s.active = true AND (s.expiresAt IS NULL OR s.expiresAt > :now)")
    long countActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);

    @Query("SELECT COUNT(s) FROM ShortUrl s WHERE s.userId = :userId AND s.expiresAt IS NOT NULL AND s.expiresAt <= :now")
    long countExpiredByUserId(@Param("userId") UUID userId, @Param("now") Instant now);

    List<ShortUrl> findByUserIdOrderByClickCountDesc(UUID userId, Pageable pageable);

    List<ShortUrl> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(s.clickCount), 0) FROM ShortUrl s")
    long sumAllClickCounts();

    @Query("SELECT COUNT(s) FROM ShortUrl s WHERE s.active = true AND (s.expiresAt IS NULL OR s.expiresAt > :now)")
    long countAllActive(@Param("now") Instant now);

    @Query("SELECT COUNT(s) FROM ShortUrl s WHERE s.active = false")
    long countAllDisabled();

    @Query("SELECT COUNT(s) FROM ShortUrl s WHERE s.expiresAt IS NOT NULL AND s.expiresAt <= :now")
    long countAllExpired(@Param("now") Instant now);
}
