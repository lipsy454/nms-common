package com.example.deviceDiscovery.controller;

import com.example.deviceDiscovery.service.PerformanceMonitoringService;
import com.example.deviceDiscovery.service.TicketService;
import com.example.deviceDiscovery.service.AiPredictionService;
import com.example.deviceDiscovery.repository.TicketRepository;
import com.example.deviceDiscovery.model.Device;
import com.example.deviceDiscovery.model.PerformanceMetrics;
import com.example.deviceDiscovery.repository.DeviceRepository;
import com.example.deviceDiscovery.repository.PerformanceMetricsRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DiscoveryController {

    private final PerformanceMonitoringService monitoringService;
    private final TicketRepository ticketRepo;
    private final DeviceRepository deviceRepo;
    private final AiPredictionService aiService;
    private final PerformanceMetricsRepository metricsRepo;
    private final TicketService ticketService;

    // Fixed Constructor: Now correctly assigns metricsRepo
    public DiscoveryController(PerformanceMonitoringService monitoringService, 
                               TicketRepository ticketRepo, 
                               DeviceRepository deviceRepo,
                               AiPredictionService aiService,
                               PerformanceMetricsRepository metricsRepo,
                               TicketService ticketService) {
        this.monitoringService = monitoringService;
        this.ticketRepo = ticketRepo;
        this.deviceRepo = deviceRepo;
        this.aiService = aiService;
        this.metricsRepo = metricsRepo; 
        this.ticketService = ticketService;// Added this assignment
    }

    @GetMapping("/home")
    public String home(Model model) {

        model.addAttribute("deviceCount", deviceRepo.count());
        model.addAttribute("ticketCount", ticketRepo.count());

        List<Device> devices = deviceRepo.findAll();
        double totalScore = 0;
        int count = 0;

        for (Device d : devices) {

            Optional<PerformanceMetrics> latest =
                    metricsRepo.findTopByIpAddressOrderByTimestampDesc(d.getIpAddress());

            if (latest.isPresent()) {
                PerformanceMetrics m = latest.get();

                double score = PerformanceMonitoringService.calculateHealthScore(
                        m.getCpuUsage(),
                        m.getMemoryUsage(),
                        m.getDiskUsage(),
                        m.getStatus()
                );

                totalScore += score;
                count++;
            }
        }

        double avgHealthScore = (count > 0) ? totalScore / count : 0;

        model.addAttribute("healthScore", Math.round(avgHealthScore));

        return "home";
    }
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("devices", monitoringService.getDashboardData());
        return "dashboard";
    }

    @GetMapping("/tickets")
    public String tickets(Model model) {
        model.addAttribute("tickets", ticketRepo.findAll());
        return "tickets";
    }

    @GetMapping("/ai-insights")
    public String aiInsights(Model model) {
        model.addAttribute("predictions", aiService.getRamPredictions());
        return "ai-insights";
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/home";
    }

    /**
     * Corrected Metrics Page Mapping
     */
    @GetMapping("/metrics")
    public String viewMetrics(Model model) {
        // FIX: Pulling data from Repository (Entities) instead of MonitoringService (DTOs)
        List<PerformanceMetrics> metricsList = metricsRepo.findAll(); 

        // Calculations using PerformanceMetrics fields
        double avgLat = metricsList.stream().mapToDouble(PerformanceMetrics::getLatency).average().orElse(0.0);
        double avgProc = metricsList.stream().mapToInt(PerformanceMetrics::getProcessCount).average().orElse(0.0);
        double totalTraf = metricsList.stream().mapToDouble(PerformanceMetrics::getNetworkTraffic).sum();
        double avgUptime = metricsList.stream().mapToLong(PerformanceMetrics::getUptime).average().orElse(0.0);

        // Add to model
        model.addAttribute("allMetrics", metricsList);
        model.addAttribute("avgLatency", Math.round(avgLat * 10.0) / 10.0);
        model.addAttribute("avgProcesses", (int) avgProc);
        model.addAttribute("totalTraffic", Math.round(totalTraf * 100.0) / 100.0);
        model.addAttribute("avgUptime", Math.round(avgUptime));

        return "metrics";
    }

    @PostMapping("/device/diagnose")
    public String diagnoseDevice(@RequestParam String ip, RedirectAttributes ra) {
        Optional<PerformanceMetrics> metricsOpt = metricsRepo.findTopByIpAddressOrderByTimestampDesc(ip);

        if (metricsOpt.isEmpty()) {
            ra.addFlashAttribute("message", "Error: No diagnostic data available for " + ip);
            ra.addFlashAttribute("messageType", "error");
            return "redirect:/dashboard";
        }

        PerformanceMetrics m = metricsOpt.get();
        
        // Call the shared Service method!
        double healthScore = PerformanceMonitoringService.calculateHealthScore(
            m.getCpuUsage(), m.getMemoryUsage(), m.getDiskUsage(), m.getStatus()
        );

        String status = (healthScore >= 75) ? "HEALTHY" : (healthScore >= 50) ? "DEGRADED" : "CRITICAL";
        String type = (healthScore >= 75) ? "success" : (healthScore >= 50) ? "warning" : "error";

        String message = String.format("Diagnostic Report for %s: Score %.1f/100. Status: %s.", ip, healthScore, status);
        
        ra.addFlashAttribute("message", message);
        ra.addFlashAttribute("messageType", type);

        return "redirect:/dashboard";
    }    @GetMapping("/topology")
    public String showTopology(Model model) {
        // We use the dashboard data so we can color the nodes based on UP/DOWN status
        model.addAttribute("devices", monitoringService.getDashboardData());
        return "topology";
    }
 // ... (keep existing fields and constructor) ...

    /**
     * Updates the status of a specific ticket (e.g., OPEN to RESOLVED)
     */
    @PostMapping("/tickets/update-status")
    public String updateStatus(@RequestParam(required = false) Long id, 
                               @RequestParam(required = false) String status,
                               RedirectAttributes ra) {
        
        if (id == null || status == null || status.isEmpty()) {
            ra.addFlashAttribute("message", "Error: Missing Ticket ID or Status");
            ra.addFlashAttribute("messageType", "danger");
            return "redirect:/tickets";
        }

        try {
            ticketService.updateTicketStatus(id, status);
            ra.addFlashAttribute("message", "Ticket #" + id + " updated to " + status);
            ra.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            ra.addFlashAttribute("message", "Failed to update ticket: " + e.getMessage());
            ra.addFlashAttribute("messageType", "danger");
        }

        return "redirect:/tickets"; 
    } 
}