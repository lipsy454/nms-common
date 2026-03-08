package com.example.deviceDiscovery.service;
import java.net.InetAddress;

public class NetworkUtils {

    public static boolean isAlive(String ip) {
        try {
            return InetAddress.getByName(ip).isReachable(2000);
        } catch (Exception e) {
            return false;
        }
    }
}
