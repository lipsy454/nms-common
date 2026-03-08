package com.example.deviceDiscovery.service;

import com.example.deviceDiscovery.model.Device;
import com.example.deviceDiscovery.repository.DeviceRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AssetAutomationService {

    private final ArpScannerService arpService;
    private final DiscoveryService discoveryService;
    private final DeviceRepository deviceRepo;
    private final EmailService emailService;

    public AssetAutomationService(ArpScannerService arpService, 
                                  DiscoveryService discoveryService, 
                                  DeviceRepository deviceRepo,
                                  EmailService emailService) {
        this.arpService = arpService;
        this.discoveryService = discoveryService;
        this.deviceRepo = deviceRepo;
        this.emailService = emailService;
    }

    /**
     * Runs every 60 seconds to detect and onboard new devices
     */
    @Scheduled(fixedRate = 60000)
    public void runAutoDiscovery() {
        System.out.println("🚀 Auto-Discovery Cycle Started...");

        // 1. Get all IPs currently visible on Wi-Fi/Network via your ARP Service
        List<String> discoveredIps = arpService.getArpIps();

        for (String ip : discoveredIps) {
            // 2. Check if device is already known
            if (!deviceRepo.existsByIpAddress(ip)) {
                
                System.out.println("📡 New Asset Detected: " + ip + ". Probing info...");

                // 3. Automatically fetch detailed info (SNMP/SSH)
                Device newDevice = discoveryService.probeDevice(ip);

                // 4. Save to Database
                deviceRepo.save(newDevice);

                // 5. Send Alert for the new discovery
                emailService.sendAlert("🆕 New Asset Found", 
                    "A new device was automatically added to NetGuard.\n" +
                    "IP: " + ip + "\n" +
                    "Name: " + newDevice.getDeviceName() + "\n" +
                    "CPU: " + newDevice.getCpuInfo());
                
                System.out.println("✅ Onboarded: " + ip);
            }
        }
    }
}