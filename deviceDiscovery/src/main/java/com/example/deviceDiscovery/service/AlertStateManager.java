package com.example.deviceDiscovery.service;


import org.springframework.stereotype.Component;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Component
public class AlertStateManager {

    private final Map<String, Boolean> cpuAlert = new ConcurrentHashMap<>();
    private final Map<String, Boolean> memoryAlert = new ConcurrentHashMap<>();
    private final Map<String, Boolean> diskAlert = new ConcurrentHashMap<>();

    public boolean isCpuAlertActive(String ip) {
        return cpuAlert.getOrDefault(ip, false);
    }

    public void setCpuAlert(String ip, boolean state) {
        cpuAlert.put(ip, state);
    }

    public boolean isMemoryAlertActive(String ip) {
        return memoryAlert.getOrDefault(ip, false);
    }

    public void setMemoryAlert(String ip, boolean state) {
        memoryAlert.put(ip, state);
    }

    public boolean isDiskAlertActive(String ip) {
        return diskAlert.getOrDefault(ip, false);
    }

    public void setDiskAlert(String ip, boolean state) {
        diskAlert.put(ip, state);
    }
}