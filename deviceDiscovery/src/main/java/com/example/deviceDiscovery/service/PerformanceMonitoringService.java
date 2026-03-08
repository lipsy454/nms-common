package com.example.deviceDiscovery.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.example.deviceDiscovery.dto.DashboardDTO;
import com.example.deviceDiscovery.model.Device;
import com.example.deviceDiscovery.model.PerformanceMetrics;
import com.example.deviceDiscovery.repository.DeviceRepository;
import com.example.deviceDiscovery.repository.PerformanceMetricsRepository;

@Service
public class PerformanceMonitoringService {

    private final DeviceRepository deviceRepo;
    private final PerformanceMetricsRepository metricsRepo;
    private final SnmpDiscoveryService snmp;
    private final EmailService email;
    private final AlertStateManager alertState;
    private final TicketService ticketService;

    public PerformanceMonitoringService(
            DeviceRepository deviceRepo,
            PerformanceMetricsRepository metricsRepo,
            SnmpDiscoveryService snmp,
            EmailService email,
            AlertStateManager alertState,
            TicketService ticketService) {

        this.deviceRepo = deviceRepo;
        this.metricsRepo = metricsRepo;
        this.snmp = snmp;
        this.email = email;
        this.alertState = alertState;
        this.ticketService = ticketService;
    }

    @Async
    @Scheduled(fixedDelay = 30000)
    public void monitor() {
        System.out.println("🔄 Monitoring started at: " + LocalDateTime.now());
        List<Device> devices = deviceRepo.findAll();

        if (devices.isEmpty()) {
            System.out.println("⚠️ No devices found in DB to monitor.");
            return;
        }

        for (Device d : devices) {
            String ip = d.getIpAddress();
            String deviceName = d.getDeviceName();

            try {
                PerformanceMetrics m = new PerformanceMetrics();
                m.setIpAddress(ip);
                m.setCpuUsage(snmp.getCpuUsage(ip));
                m.setMemoryUsage(snmp.getMemoryUsage(ip));
                m.setDiskUsage(snmp.getDiskUsage(ip));
                m.setNetworkTraffic(snmp.getRawNetworkBytes(ip));
                m.setProcessCount(snmp.getProcessCount(ip));
                m.setLatency(snmp.getLatency(ip));
                m.setStatus(snmp.getStatus(ip));
                m.setTimestamp(LocalDateTime.now());

                metricsRepo.save(m);

                checkThreshold(deviceName, ip,
                        m.getCpuUsage(),
                        m.getMemoryUsage(),
                        m.getDiskUsage(),
                        m.getNetworkTraffic());

            } catch (Exception e) {
                System.out.println("❌ Monitoring FAILED for: " + ip);
                e.printStackTrace();
            }
        }
        System.out.println("✅ Monitoring cycle completed\n");
    }

    private void checkThreshold(String deviceName, String ip,
                                double cpu, double mem, double disk, double traffic) {
        StringBuilder alert = new StringBuilder();

        if (cpu > 80 && !alertState.isCpuAlertActive(ip)) {
            alertState.setCpuAlert(ip, true);
            ticketService.createTicket(deviceName, ip, "CPU HIGH", "CRITICAL",
                    "CPU usage exceeded threshold", cpu + "%", LocalDateTime.now());
            alert.append("CPU HIGH: ").append(cpu).append("%\n");
        } else if (cpu <= 80) {
            alertState.setCpuAlert(ip, false);
        }

        if (mem > 85 && !alertState.isMemoryAlertActive(ip)) {
            alertState.setMemoryAlert(ip, true);
            ticketService.createTicket(deviceName, ip, "MEMORY HIGH", "CRITICAL",
                    "Memory usage exceeded threshold", mem + "%", LocalDateTime.now());
            alert.append("MEMORY HIGH: ").append(mem).append("%\n");
        } else if (mem <= 85) {
            alertState.setMemoryAlert(ip, false);
        }

        if (disk > 90 && !alertState.isDiskAlertActive(ip)) {
            alertState.setDiskAlert(ip, true);
            ticketService.createTicket(deviceName, ip, "DISK HIGH", "CRITICAL",
                    "Disk usage exceeded threshold", disk + "%", LocalDateTime.now());
            alert.append("DISK HIGH: ").append(disk).append("%\n");
        } else if (disk <= 90) {
            alertState.setDiskAlert(ip, false);
        }

        if (traffic > 500) {
            ticketService.createTicket(deviceName, ip, "NETWORK HIGH", "WARNING",
                    "Traffic exceeded threshold", traffic + " MB", LocalDateTime.now());
            alert.append("NETWORK HIGH: ").append(traffic).append(" MB\n");
        }

        if (alert.length() > 0) {
            email.sendAlert("🚨 ALERT - " + deviceName + " (" + ip + ")", alert.toString());
        }
    }

    public List<DashboardDTO> getDashboardData() {
        List<Device> allDevices = deviceRepo.findAll();
        List<DashboardDTO> dashboard = new ArrayList<>();

        for (Device d : allDevices) {
            Optional<PerformanceMetrics> latest = metricsRepo.findTopByIpAddressOrderByTimestampDesc(d.getIpAddress());
            DashboardDTO dto = new DashboardDTO();
            dto.setDeviceName(d.getDeviceName());
            dto.setIpAddress(d.getIpAddress());

            // --- START: ADDED INTERFACE MAPPING ---
            // This takes the real interfaces from the DB and puts them into the DTO for the frontend
            if (d.getInterfaces() != null && !d.getInterfaces().isEmpty()) {
                List<DashboardDTO.InterfaceInfo> interfaceList = new ArrayList<>();
                for (com.example.deviceDiscovery.model.NetworkInterface iface : d.getInterfaces()) {
                    interfaceList.add(new DashboardDTO.InterfaceInfo(iface.getName(), iface.getStatus()));
                }
                dto.setInterfaces(interfaceList);
                System.out.println("✅ Attached " + interfaceList.size() + " interfaces to DTO for: " + d.getIpAddress());
            } else {
                dto.setInterfaces(new ArrayList<>()); // Keep it empty but not null
            }
            // --- END: ADDED INTERFACE MAPPING ---

            if (latest.isPresent()) {
                PerformanceMetrics m = latest.get();
                dto.setStatus(m.getStatus());
                dto.setCpuUsage(m.getCpuUsage());
                dto.setMemoryUsage(m.getMemoryUsage());
                dto.setDiskUsage(m.getDiskUsage());
                java.time.Duration duration = java.time.Duration.between(m.getTimestamp(), LocalDateTime.now());
                long seconds = duration.getSeconds();

                if (seconds < 60) {
                    dto.setLastSeen(seconds + "s ago");
                } else {
                    dto.setLastSeen(duration.toMinutes() + "m ago");
                }
            } else {
                dto.setStatus("UNKNOWN");
                dto.setCpuUsage(0.0);
                dto.setMemoryUsage(0.0);
                dto.setDiskUsage(0.0);
                dto.setLastSeen("Never");
            }
            dashboard.add(dto);
        }
        return dashboard;
        }
    
    public static double calculateHealthScore(double cpu, double mem, double disk, String status) {
        String cleanStatus = (status != null) ? status.trim() : "";
        
        if (!"UP".equalsIgnoreCase(cleanStatus)) {
            return 0.0;
        }

        // DEBUG: Add this to your console to see what numbers are being processed
        System.out.println("CALC DEBUG: CPU=" + cpu + ", MEM=" + mem + ", DISK=" + disk);

        // If your metrics are 0-1, multiply by 100. If they are already 0-100, leave as is.
        // Assuming 0-100 based on your initial prompt.
        double score = 100 - ((cpu * 0.4) + (mem * 0.4) + (disk * 0.2));
        
        // Safety clamp
        double finalScore = Math.max(0, Math.min(100, score));
        
        return finalScore; 
    }
}