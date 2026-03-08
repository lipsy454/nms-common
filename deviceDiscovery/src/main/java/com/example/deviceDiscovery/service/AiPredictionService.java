package com.example.deviceDiscovery.service;

import com.example.deviceDiscovery.model.PerformanceMetrics;
import com.example.deviceDiscovery.repository.PerformanceMetricsRepository;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AiPredictionService {

    private final PerformanceMetricsRepository metricsRepo;

    public AiPredictionService(PerformanceMetricsRepository metricsRepo) {
        this.metricsRepo = metricsRepo;
    }

    public List<Map<String, Object>> getRamPredictions() {
        List<Map<String, Object>> results = new ArrayList<>();
        List<PerformanceMetrics> allData = metricsRepo.findAll();
        
        Set<String> ips = new HashSet<>();
        allData.forEach(m -> ips.add(m.getIpAddress()));

        for (String ip : ips) {
            List<Double> yValues = allData.stream()
                .filter(m -> m.getIpAddress().equals(ip))
                .map(PerformanceMetrics::getMemoryUsage)
                .toList();

            if (yValues.size() < 2) continue;

            // Simple Linear Regression: y = mx + b
            double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
            int n = yValues.size();
            for (int i = 0; i < n; i++) {
                sumX += i;
                sumY += yValues.get(i);
                sumXY += i * yValues.get(i);
                sumX2 += i * i;
            }

            double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
            double intercept = (sumY - slope * sumX) / n;

            // Predict minutes until 100%
            double minutesRemaining = (slope <= 0) ? 9999 : (100 - yValues.get(n-1)) / slope;

            Map<String, Object> prediction = new HashMap<>();
            prediction.put("ipAddress", ip);
            prediction.put("deviceName", "Device " + ip.substring(ip.lastIndexOf('.') + 1));
            prediction.put("currentUsage", yValues.get(n-1));
            prediction.put("slope", slope);
            prediction.put("minutesRemaining", Math.round(minutesRemaining));
            results.add(prediction);
        }
        return results;
    }
}