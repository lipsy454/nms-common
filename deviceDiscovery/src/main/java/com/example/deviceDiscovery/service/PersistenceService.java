package com.example.deviceDiscovery.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.deviceDiscovery.model.Device;
import com.example.deviceDiscovery.repository.DeviceRepository;

@Service
public class PersistenceService {

    private final DeviceRepository deviceRepository;

    public PersistenceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public Device save(Device device) {
        return deviceRepository.save(device);
    }

	public Optional<Device> findById(Long id) {
		return deviceRepository.findById(id);
	}

	public List<Device> findAll() {
		return deviceRepository.findAll();
	}
}
