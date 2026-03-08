package com.example.deviceDiscovery.service;

import com.jcraft.jsch.*;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

@Service
public class SshDiscoveryService {

    private static final String USER = "discoveryUser";
    private static final String PASSWORD = "StrongPassword123!";

    public Map<String, String> discoverDetails(String ip) {

        Map<String, String> result = new HashMap<>();

        Session session = null;
        ChannelExec channel = null;

        try {
            JSch jsch = new JSch();
            session = jsch.getSession(USER, ip, 22);
            session.setPassword(PASSWORD);
            session.setConfig("StrictHostKeyChecking", "no");

            session.connect(5000);

            // ⭐ Execute systeminfo
            channel = (ChannelExec) session.openChannel("exec");
            channel.setCommand("cmd /c systeminfo");
            channel.setInputStream(null);

            InputStream input = channel.getInputStream();
            channel.connect();

            StringBuilder output = new StringBuilder();
            byte[] buffer = new byte[1024];

            while (true) {
                while (input.available() > 0) {
                    int i = input.read(buffer);
                    if (i < 0) break;
                    output.append(new String(buffer, 0, i));
                }
                if (channel.isClosed()) break;
                Thread.sleep(200);
            }

            String data = output.toString();

            // ⭐ PARSE OUTPUT
            parseSystemInfo(data, result);

        } catch (Exception e) {
            result.put("error", e.getMessage());
        } finally {
            if (channel != null) channel.disconnect();
            if (session != null) session.disconnect();
        }

        return result;
    }

    // ================= PARSER =================

    private void parseSystemInfo(String data, Map<String, String> result) {

        String[] lines = data.split("\\r?\\n");

        for (int i = 0; i < lines.length; i++) {

            String line = lines[i].trim();

            // ✅ CPU (value is in NEXT line)
            if (line.startsWith("Processor(s):")) {
                if (i + 1 < lines.length) {
                    result.put("cpu", lines[i + 1].trim());
                }
            }

            // ✅ Total Memory
            if (line.startsWith("Total Physical Memory:")) {
                result.put("totalMemory", line.split(":", 2)[1].trim());
            }

            // ✅ Disk (use Virtual Memory as approximation)
            if (line.startsWith("Virtual Memory: Max Size:")) {
                result.put("totalDisk", line.split(":", 2)[1].trim());
            }

            if (line.startsWith("Virtual Memory: Available:")) {
                result.put("freeDisk", line.split(":", 2)[1].trim());
            }
        }

        // ⭐ Format disk info
        String total = result.getOrDefault("totalDisk", "N/A");
        String free = result.getOrDefault("freeDisk", "N/A");

        result.put("diskInfo", "Total: " + total + " Free: " + free);
    }
}