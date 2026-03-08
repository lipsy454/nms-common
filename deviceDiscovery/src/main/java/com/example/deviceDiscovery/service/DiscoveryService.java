package com.example.deviceDiscovery.service;

import com.example.deviceDiscovery.model.Device;
import com.example.deviceDiscovery.model.NetworkInterface;
import com.example.deviceDiscovery.model.PerformanceMetrics;
import com.example.deviceDiscovery.repository.DeviceRepository;
import com.example.deviceDiscovery.repository.PerformanceMetricsRepository;
import com.example.deviceDiscovery.repository.NetworkInterfaceRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class DiscoveryService {

    private final ArpScannerService arpService;
    private final SnmpDiscoveryService snmpService;
    private final SshDiscoveryService sshService;
    private final DeviceRepository deviceRepo;
    private final PerformanceMetricsRepository metricsRepo;
    private final NetworkInterfaceRepository interfaceRepo;
    private final TicketService ticketService; 
    private final EmailService emailService;   

    // NEW: Track last interface update to prevent "10-second stacking"
    private final Map<String, LocalDateTime> lastInterfaceUpdate = new HashMap<>();

    public DiscoveryService(ArpScannerService arpService, 
                            SnmpDiscoveryService snmpService, 
                            SshDiscoveryService sshService, 
                            DeviceRepository deviceRepo,
                            PerformanceMetricsRepository metricsRepo,
                            NetworkInterfaceRepository interfaceRepo, 
                            TicketService ticketService,
                            EmailService emailService) {
        this.arpService = arpService;
        this.snmpService = snmpService;
        this.sshService = sshService;
        this.deviceRepo = deviceRepo;
        this.metricsRepo = metricsRepo;
        this.interfaceRepo = interfaceRepo;
        this.ticketService = ticketService;
        this.emailService = emailService;
    }

    @Async
    @Scheduled(fixedRate = 30000) 
    @Transactional 
    public void runDynamicMonitorCycle() {
        System.out.println("🚀 [DYNAMIC CYCLE START] " + LocalDateTime.now());
        
        List<String> liveIps = arpService.getArpIps();
        System.out.println("📡 ARP found " + liveIps.size() + " active devices.");

        for (String ip : liveIps) {
            try {
                // 1. AUTO-ONBOARDING LOGIC
                Device device = deviceRepo.findByIpAddress(ip);
                if (device == null) {
                    device = probeDevice(ip);
                    device = deviceRepo.save(device);
                    System.out.println("💾 New Device Saved: " + ip);
                    updateInterfaces(ip, device, true); // Force update for new device
                } else {
                    // Smart Update: Only refresh interfaces every 5 minutes to save DB resources
                    if (shouldUpdateInterfaces(ip)) {
                        updateInterfaces(ip, device, false);
                    }
                }

                // 2. REAL-TIME MONITORING (All original features preserved)
                System.out.println("🔍 Monitoring Live IP: " + ip);
                
                PerformanceMetrics m = new PerformanceMetrics();
                m.setIpAddress(ip);
                m.setTimestamp(LocalDateTime.now());
                
                m.setCpuUsage(snmpService.getCpuUsage(ip));
                m.setMemoryUsage(snmpService.getMemoryUsage(ip));
                m.setDiskUsage(snmpService.getDiskUsage(ip));
                m.setLatency(snmpService.getLatency(ip));
                m.setStatus(snmpService.getStatus(ip));
                m.setUptime(snmpService.getUptime(ip));
                m.setProcessCount(snmpService.getProcessCount(ip));
                m.setNetworkTraffic(snmpService.getRawNetworkBytes(ip)); // Restored feature

                metricsRepo.save(m); 

                checkAlerts(ip, m);

            } catch (Exception e) {
                System.err.println("❌ Failed to monitor " + ip + " -> " + e.getMessage());
            }
        }
        System.out.println("🏁 [DYNAMIC CYCLE COMPLETE]");
    }

    // Helper: Logic to prevent constant DB wiping every 10 seconds
    private boolean shouldUpdateInterfaces(String ip) {
        LocalDateTime lastUpdate = lastInterfaceUpdate.get(ip);
        return lastUpdate == null || lastUpdate.isBefore(LocalDateTime.now().minusMinutes(5));
    }

    // UPDATED: Proper Interface Sync Logic
    @Transactional
    protected void updateInterfaces(String ip, Device device, boolean force) {
        try {
            List<NetworkInterface> discovered = snmpService.discoverInterfaces(ip, device);
            if (!discovered.isEmpty()) {
                // Feature: Deep Clean before Save
                interfaceRepo.deleteByDevice(device); 
                interfaceRepo.flush(); // Ensure delete finishes before insert starts
                
                interfaceRepo.saveAll(discovered);
                lastInterfaceUpdate.put(ip, LocalDateTime.now());
                System.out.println("🔌 Interfaces Synced (Total: " + discovered.size() + ") for: " + ip);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Interface Sync Failed for " + ip + ": " + e.getMessage());
        }
    }

    public Device probeDevice(String ip) {
        Device device = new Device();
        device.setIpAddress(ip);
        // Using getSnmpValue as per original feature
        device.setDeviceName(snmpService.getSnmpValue(ip, "1.3.6.1.2.1.1.5.0"));
        device.setDescription(snmpService.getSnmpValue(ip, "1.3.6.1.2.1.1.1.0"));
        
        var sshData = sshService.discoverDetails(ip);
        device.setCpuInfo(sshData.getOrDefault("cpu", "N/A"));
        device.setTotalMemory(sshData.getOrDefault("totalMemory", "N/A"));
        device.setDiskInfo(sshData.getOrDefault("diskInfo", "N/A"));
        
        return device;
    }

    private void checkAlerts(String ip, PerformanceMetrics m) {
        // Original Feature: Multi-channel Alerting (Tickets + Email)
        if (m.getCpuUsage() > 85) {
            ticketService.createTicket("Dynamic Device", ip, "CPU HIGH", "CRITICAL", 
                "Usage: " + m.getCpuUsage() + "%", String.valueOf(m.getCpuUsage()), LocalDateTime.now());
            emailService.sendAlert("🚨 High CPU on " + ip, "Current usage is " + m.getCpuUsage() + "%");
        }
    }
}