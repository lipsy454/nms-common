package com.example.deviceDiscovery.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.deviceDiscovery.model.Device;

public interface DeviceRepository extends JpaRepository<Device, Long> {

	Optional<Device> findAllByIpAddress(String ip);
	boolean existsByIpAddress(String ipAddress);
	Device findByIpAddress(String ipAddress);

    // Also used in your DiscoveryService
	}
