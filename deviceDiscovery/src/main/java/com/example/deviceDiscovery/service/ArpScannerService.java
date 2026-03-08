package com.example.deviceDiscovery.service;

import org.springframework.stereotype.Service;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

@Service
public class ArpScannerService {

    public List<String> getArpIps() {
        List<String> ips = new ArrayList<>();
        String subnet = "172.31.173"; 

        // 1. Ping Sweep to force ARP table population
        try {
            for (int i = 1; i < 255; i++) {
                String host = subnet + "." + i;
                InetAddress.getByName(host).isReachable(50); 
            }
        } catch (Exception e) {}

        // 2. Read ARP table
        try {
            Process process = Runtime.getRuntime().exec("arp -a");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.contains(subnet + ".")) {
                    // Extract IP using regex or split depending on OS output
                    String[] parts = line.split("\\s+");
                    for(String part : parts) {
                        if(part.startsWith(subnet + ".")) {
                            if (!part.endsWith(".255") && !part.endsWith(".0")) {
                                if(!ips.contains(part)) ips.add(part);
                            }
                            break;
                        }
                    }
                }
            }
            String localIp = InetAddress.getLocalHost().getHostAddress();
            if (!ips.contains(localIp)) ips.add(localIp);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return ips;
    }
}