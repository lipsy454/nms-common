package com.example.deviceDiscovery.dto;

import java.util.List;

public class DashboardDTO {

    private String deviceName;
    private String ipAddress;
    private String status;
    private double cpuUsage;
    private double memoryUsage;
    private double diskUsage;
    private String lastSeen;
    private double healthScore;
    
    // --- NEW FIELD FOR INTERFACES ---
    private List<InterfaceInfo> interfaces;

    // 1. Default (No-Args) Constructor
    public DashboardDTO() {
    }

    // 2. All-Args Constructor (Updated to include new fields if needed)
    public DashboardDTO(String deviceName, String ipAddress, String status, 
                        double cpuUsage, double memoryUsage, double diskUsage,double healthScore) {
        this.deviceName = deviceName;
        this.ipAddress = ipAddress;
        this.status = status;
        this.cpuUsage = cpuUsage;
        this.memoryUsage = memoryUsage;
        this.diskUsage = diskUsage;
        this.healthScore=healthScore;
    }

    // --- NEW INNER CLASS FOR NESTED DATA ---
    public static class InterfaceInfo {
        private String name;
        private String status;

        public InterfaceInfo(String name, String status) {
            this.name = name;
            this.status = status;
        }
        
        // Getters (Required for Thymeleaf to read the values)
        public String getName() { return name; }
        public String getStatus() { return status; }
    }

    // --- GETTERS AND SETTERS ---
    
    public List<InterfaceInfo> getInterfaces() { return interfaces; }
    public void setInterfaces(List<InterfaceInfo> interfaces) { this.interfaces = interfaces; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getCpuUsage() { return cpuUsage; }
    public void setCpuUsage(double cpuUsage) { this.cpuUsage = cpuUsage; }

    public double getMemoryUsage() { return memoryUsage; }
    public void setMemoryUsage(double memoryUsage) { this.memoryUsage = memoryUsage; }

    public double getDiskUsage() { return diskUsage; }
    public void setDiskUsage(double diskUsage) { this.diskUsage = diskUsage; }

    public String getLastSeen() { return lastSeen; }
    public void setLastSeen(String lastSeen) { this.lastSeen = lastSeen; }
    public double getHealthScore() { return healthScore; }
    public void setHealthScore(double healthScore) { this.healthScore = healthScore; }
}