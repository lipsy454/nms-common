package com.example.deviceDiscovery.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    private final String TO = "lipsysheela@gmail.com";

    public void sendAlert(String subject, String body) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(TO);
        msg.setSubject(subject);
        msg.setText(body);
        mailSender.send(msg);
    }
}