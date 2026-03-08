package com.example.deviceDiscovery.model;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class PerformanceMetrics {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="cpu_usage")
    private double cpuUsage;

    @Column(name="disk_usage")
    private double diskUsage;

    @Column(name="ip_address")
    private String ipAddress;

    @Column(name="latency")
    private double latency;

    @Column(name="memory_usage")
    private double memoryUsage;

    @Column(name="network_traffic")
    private double networkTraffic;

    @Column(name="process_count")
    private int processCount;

    @Column(name="status")
    private String status;

    @Column(name="temperature")
    private double temperature;

    @Column(name="timestamp")
    private LocalDateTime timestamp;

    @Column(name="uptime")
    private long uptime;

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

	public double getCpuUsage() {
		return cpuUsage;
	}

	public void setCpuUsage(double cpuUsage) {
		this.cpuUsage = cpuUsage;
	}

	public double getMemoryUsage() {
		return memoryUsage;
	}

	public void setMemoryUsage(double memoryUsage) {
		this.memoryUsage = memoryUsage;
	}

	public double getDiskUsage() {
		return diskUsage;
	}

	public void setDiskUsage(double diskUsage) {
		this.diskUsage = diskUsage;
	}

	public double getNetworkTraffic() {
		return networkTraffic;
	}

	public void setNetworkTraffic(double networkTraffic) {
		this.networkTraffic = networkTraffic;
	}

	public long getUptime() {
		return uptime;
	}

	public void setUptime(long uptime) {
		this.uptime = uptime;
	}

	public int getProcessCount() {
		return processCount;
	}

	public void setProcessCount(int processCount) {
		this.processCount = processCount;
	}

	public double getTemperature() {
		return temperature;
	}

	public void setTemperature(double temperature) {
		this.temperature = temperature;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public double getLatency() {
		return latency;
	}

	public void setLatency(double latency) {
		this.latency = latency;
	}

	public LocalDateTime getTimestamp() {
		return timestamp;
	}

	public void setTimestamp(LocalDateTime timestamp) {
		this.timestamp = timestamp;
	}

    // getters & setters...
    
}