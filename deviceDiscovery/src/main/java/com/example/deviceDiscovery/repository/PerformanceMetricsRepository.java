package com.example.deviceDiscovery.repository;


import com.example.deviceDiscovery.model.PerformanceMetrics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository

public interface PerformanceMetricsRepository extends JpaRepository<PerformanceMetrics, Long> {

    List<PerformanceMetrics> findByIpAddress(String ipAddress);

    @Query("""
        SELECT pm FROM PerformanceMetrics pm
        WHERE pm.timestamp = (
            SELECT MAX(p2.timestamp)
            FROM PerformanceMetrics p2
            WHERE p2.ipAddress = pm.ipAddress
        )
    """)
    List<PerformanceMetrics> findLatestMetricsPerDevice();
    boolean existsByIpAddress(String ipAddress);
 // Change this line:
    Optional<PerformanceMetrics> findTopByIpAddressOrderByTimestampDesc(String ipAddress);}