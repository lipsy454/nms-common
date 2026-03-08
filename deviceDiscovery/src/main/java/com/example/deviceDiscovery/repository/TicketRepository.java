package com.example.deviceDiscovery.repository;

import com.example.deviceDiscovery.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
}