package com.example.deviceDiscovery.service;

import com.example.deviceDiscovery.model.Ticket;
import com.example.deviceDiscovery.repository.TicketRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class TicketService {

    private final TicketRepository repo;

    public TicketService(TicketRepository repo) {
        this.repo = repo;
    }

    // ✅ Create detailed ticket
    public void createTicket(String deviceName,
                             String ip,
                             String issueType,
                             String severity,
                             String description,
                             String metricValue,
                             LocalDateTime time) {

        Ticket t = new Ticket();

        t.setDeviceName(deviceName);
        t.setIpAddress(ip);
        t.setIssueType(issueType);
        t.setSeverity(severity);
        t.setStatus("OPEN");   // Default status
        t.setDescription(description);
        t.setMetricValue(metricValue);
        t.setCreatedTime(time);

        repo.save(t);
    }
    public void updateTicketStatus(Long ticketId, String newStatus) {
        Ticket ticket = repo.findById(ticketId)
            .orElseThrow(() -> new RuntimeException("Ticket not found"));
        
        ticket.setStatus(newStatus);
        repo.save(ticket);
        
        System.out.println("✅ Ticket #" + ticketId + " updated to: " + newStatus);
    }
}