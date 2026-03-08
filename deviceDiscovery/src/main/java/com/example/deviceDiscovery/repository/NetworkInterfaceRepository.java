package com.example.deviceDiscovery.repository;

import com.example.deviceDiscovery.model.Device;
import com.example.deviceDiscovery.model.NetworkInterface;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface NetworkInterfaceRepository extends JpaRepository<NetworkInterface, Long> {

    // Find interfaces belonging to a specific device
    List<NetworkInterface> findByDevice(Device device);

    // CRITICAL: This allows the DiscoveryService to clear old ports 
    // before saving fresh ones to prevent duplicates.
    @Modifying
    @Transactional
    void deleteByDevice(Device device);
}