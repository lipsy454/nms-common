package com.example.deviceDiscovery.model;

import java.util.List;

import jakarta.persistence.*;

@Entity
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String ipAddress;
    private String deviceName;
    private String description;
    private long uptime;
    private String location;

    private String cpuInfo;
    private String totalMemory;
    private String diskInfo;
    @OneToMany(mappedBy = "device", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<NetworkInterface> interfaces;
 // Inside com.example.deviceDiscovery.model.Device
    private double healthScore;

    public double getHealthScore() { return healthScore; }
    public void setHealthScore(double healthScore) { this.healthScore = healthScore; }
    // Getter and Setter
    public List<NetworkInterface> getInterfaces() { return interfaces; }
    public void setInterfaces(List<NetworkInterface> interfaces) { this.interfaces = interfaces; }
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public String getIpAddress() {
		return ipAddress;
	}
	public void setIpAddress(String ipAddress) {
		this.ipAddress = ipAddress;
	}
	public String getDeviceName() {
		return deviceName;
	}
	public void setDeviceName(String deviceName) {
		this.deviceName = deviceName;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public long getUptime() {
		return uptime;
	}
	public void setUptime(long uptime) {
		this.uptime = uptime;
	}
	public String getLocation() {
		return location;
	}
	public void setLocation(String location) {
		this.location = location;
	}
	public String getCpuInfo() {
		return cpuInfo;
	}
	public void setCpuInfo(String cpuInfo) {
		this.cpuInfo = cpuInfo;
	}
	public String getTotalMemory() {
		return totalMemory;
	}
	public void setTotalMemory(String totalMemory) {
		this.totalMemory = totalMemory;
	}
	public String getDiskInfo() {
		return diskInfo;
	}
	public void setDiskInfo(String diskInfo) {
		this.diskInfo = diskInfo;
	}

    // getters & setters
}
