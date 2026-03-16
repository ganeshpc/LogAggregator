package com.logaggregator.repository;

import com.logaggregator.model.LogEntry;
import com.logaggregator.model.LogLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for LogEntry entity with custom query methods.
 */
@Repository
public interface LogEntryRepository extends JpaRepository<LogEntry, Long> {

    Page<LogEntry> findByServiceName(String serviceName, Pageable pageable);

    Page<LogEntry> findByLogLevel(LogLevel logLevel, Pageable pageable);

    Page<LogEntry> findByServiceNameAndLogLevel(String serviceName, LogLevel logLevel, Pageable pageable);

    Page<LogEntry> findByTimestampBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);

    Page<LogEntry> findByServiceNameAndTimestampBetween(
            String serviceName, LocalDateTime start, LocalDateTime end, Pageable pageable);

    @Query("SELECT l FROM LogEntry l WHERE " +
           "(:serviceName IS NULL OR l.serviceName = :serviceName) AND " +
           "(:logLevel IS NULL OR l.logLevel = :logLevel) AND " +
           "(:startTime IS NULL OR l.timestamp >= :startTime) AND " +
           "(:endTime IS NULL OR l.timestamp <= :endTime) AND " +
           "(:keyword IS NULL OR LOWER(l.message) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<LogEntry> findByFilters(
            @Param("serviceName") String serviceName,
            @Param("logLevel") LogLevel logLevel,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("keyword") String keyword,
            Pageable pageable);

    @Query("SELECT l FROM LogEntry l WHERE l.timestamp >= :since ORDER BY l.timestamp DESC")
    List<LogEntry> findRecentLogs(@Param("since") LocalDateTime since, Pageable pageable);

    long countByServiceName(String serviceName);

    long countByLogLevel(LogLevel logLevel);

    @Query("SELECT DISTINCT l.serviceName FROM LogEntry l")
    List<String> findDistinctServiceNames();
}
