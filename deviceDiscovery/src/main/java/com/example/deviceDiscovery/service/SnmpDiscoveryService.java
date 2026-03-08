package com.example.deviceDiscovery.service;

import com.example.deviceDiscovery.model.NetworkInterface;
import com.example.deviceDiscovery.model.Device;
import org.snmp4j.*;
import org.snmp4j.event.ResponseEvent;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.smi.*;
import org.snmp4j.transport.DefaultUdpTransportMapping;
import org.snmp4j.util.DefaultPDUFactory;
import org.snmp4j.util.TreeEvent;
import org.snmp4j.util.TreeUtils;
import org.springframework.stereotype.Service;
import java.net.InetAddress;
import java.util.*;

@Service
public class SnmpDiscoveryService {

    private static final String COMMUNITY = "public";
    private static final int TIMEOUT = 1500;

    // --- NEW METHOD: DISCOVER ALL INTERFACES WITH HEX DECODING ---
    public List<NetworkInterface> discoverInterfaces(String ip, Device device) {
        List<NetworkInterface> interfaces = new ArrayList<>();
        
        String descrOid = "1.3.6.1.2.1.2.2.1.2";  // ifDescr
        String statusOid = "1.3.6.1.2.1.2.2.1.8"; // ifOperStatus

        Map<String, String> descriptions = performWalk(ip, descrOid);
        Map<String, String> statuses = performWalk(ip, statusOid);

        for (String index : descriptions.keySet()) {
            // 1. Convert HEX (49:6e:...) to Readable String
            String readableName = octetStringToString(descriptions.get(index));
            
            // 2. Format it to "Wi-Fi" or "Ethernet"
            String friendlyName = formatInterfaceName(readableName);

            // Filter out empty or non-physical driver clutter
            if (friendlyName.isEmpty() || friendlyName.contains("Miniport")) continue;

            NetworkInterface iface = new NetworkInterface();
            iface.setDevice(device);
            iface.setName(friendlyName); 
            
            String rawStatus = statuses.get(index);
            iface.setStatus("1".equals(rawStatus) ? "UP" : "DOWN");
            
            interfaces.add(iface);
        }
        return interfaces;
    }

    // Helper: Converts SNMP Hex strings (e.g., 49:6e:74...) to ASCII text
    private String octetStringToString(String snmpValue) {
        if (snmpValue == null) return "";

        // If SNMP4J returns hex, it looks like "49:6e:74..." 
        // or sometimes "49 6e 74" depending on settings.
        String cleanValue = snmpValue.trim();
        
        // Check if it contains hex separators (colons or spaces)
        if (cleanValue.matches("([0-9a-fA-F]{2}[:\\s])+[0-9a-fA-F]{2}")) {
            try {
                StringBuilder output = new StringBuilder();
                // Split by either colon or space
                String[] hexParts = cleanValue.split("[:\\s]");
                for (String hex : hexParts) {
                    int decimal = Integer.parseInt(hex, 16);
                    // Only append printable characters
                    if (decimal >= 32 && decimal <= 126) {
                        output.append((char) decimal);
                    }
                }
                return output.toString().trim();
            } catch (Exception e) {
                return snmpValue; // Return original if parsing fails
            }
        }
        return snmpValue; // It's already plain text
    }
    private String formatInterfaceName(String name) {
        if (name == null || name.isEmpty()) return "";
        String lower = name.toLowerCase();
        
        if (lower.contains("wireless") || lower.contains("wlan") || lower.contains("802.11")) 
            return "Wi-Fi";
        if (lower.contains("ethernet") || lower.contains("pci-e") || lower.contains("gigabit")) 
            return "Ethernet";
        if (lower.contains("loopback")) 
            return "Software Loopback";
        if (lower.contains("bluetooth"))
            return "Bluetooth";
            
        return name; // Return the decoded name if no specific match
    }

    // --- REMAINDER OF YOUR ORIGINAL METHODS ---

    private CommunityTarget<Address> createTarget(String ip) {
        Address address = GenericAddress.parse("udp:" + ip + "/161");
        CommunityTarget<Address> target = new CommunityTarget<>();
        target.setCommunity(new OctetString(COMMUNITY));
        target.setAddress(address);
        target.setRetries(0);
        target.setTimeout(TIMEOUT);
        target.setVersion(SnmpConstants.version2c);
        return target;
    }

    private String getSingleValue(Snmp snmp, CommunityTarget<Address> target, String oid) {
        try {
            PDU pdu = new PDU();
            pdu.add(new VariableBinding(new OID(oid)));
            pdu.setType(PDU.GET);
            ResponseEvent<?> event = snmp.send(pdu, target);
            if (event != null && event.getResponse() != null) {
                return event.getResponse().get(0).getVariable().toString();
            }
        } catch (Exception e) { return "0"; }
        return "0";
    }

    public long getRawNetworkBytes(String ip) {
        try (TransportMapping<UdpAddress> transport = new DefaultUdpTransportMapping();
             Snmp snmp = new Snmp(transport)) {
            transport.listen();
            String val = getSingleValue(snmp, createTarget(ip), "1.3.6.1.2.1.2.2.1.10.1");
            return Long.parseLong(val);
        } catch (Exception e) { return 0L; }
    }

    public double getCpuUsage(String ip) {
        try (TransportMapping<UdpAddress> transport = new DefaultUdpTransportMapping();
             Snmp snmp = new Snmp(transport)) {
            transport.listen();
            TreeUtils treeUtils = new TreeUtils(snmp, new DefaultPDUFactory());
            List<TreeEvent> events = treeUtils.getSubtree(createTarget(ip), new OID("1.3.6.1.2.1.25.3.3.1.2"));
            double total = 0; int count = 0;
            for (TreeEvent event : events) {
                if (event != null && !event.isError() && event.getVariableBindings() != null) {
                    for (VariableBinding vb : event.getVariableBindings()) {
                        total += vb.getVariable().toInt();
                        count++;
                    }
                }
            }
            return count == 0 ? 0 : total / count;
        } catch (Exception e) { return 0; }
    }

    public double getMemoryUsage(String ip) {
        try (TransportMapping<UdpAddress> transport = new DefaultUdpTransportMapping();
             Snmp snmp = new Snmp(transport)) {
            transport.listen();
            CommunityTarget<Address> target = createTarget(ip);
            long used = Long.parseLong(getSingleValue(snmp, target, "1.3.6.1.2.1.25.2.3.1.6.1"));
            long total = Long.parseLong(getSingleValue(snmp, target, "1.3.6.1.2.1.25.2.3.1.5.1"));
            return total == 0 ? 0 : (used * 100.0 / total);
        } catch (Exception e) { return 0; }
    }

    public double getDiskUsage(String ip) {
        return getMemoryUsage(ip); 
    }

    public long getUptime(String ip) {
        try (TransportMapping<UdpAddress> transport = new DefaultUdpTransportMapping();
             Snmp snmp = new Snmp(transport)) {
            transport.listen();
            String val = getSingleValue(snmp, createTarget(ip), "1.3.6.1.2.1.1.3.0");
            return Long.parseLong(val) / 100;
        } catch (Exception e) { return 0; }
    }

    public int getProcessCount(String ip) {
        try (TransportMapping<UdpAddress> transport = new DefaultUdpTransportMapping();
             Snmp snmp = new Snmp(transport)) {
            transport.listen();
            return Integer.parseInt(getSingleValue(snmp, createTarget(ip), "1.3.6.1.2.1.25.1.6.0"));
        } catch (Exception e) { return 0; }
    }

    public double getLatency(String ip) {
        try {
            long start = System.currentTimeMillis();
            if (InetAddress.getByName(ip).isReachable(TIMEOUT)) {
                return System.currentTimeMillis() - start;
            }
        } catch (Exception e) { return 0; }
        return 0;
    }

    public String getStatus(String ip) {
        try {
            return InetAddress.getByName(ip).isReachable(TIMEOUT) ? "UP" : "DOWN";
        } catch (Exception e) { return "DOWN"; }
    }

    public String getSnmpValue(String ip, String oid) {
        try (TransportMapping<UdpAddress> transport = new DefaultUdpTransportMapping();
             Snmp snmp = new Snmp(transport)) {
            transport.listen();
            return getSingleValue(snmp, createTarget(ip), oid);
        } catch (Exception e) { return "N/A"; }
    }

    public Map<String, String> performWalk(String ip, String oid) {
        Map<String, String> result = new HashMap<>();
        try {
            Address targetAddress = GenericAddress.parse("udp:" + ip + "/161");
            TransportMapping<? extends Address> transport = new DefaultUdpTransportMapping();
            Snmp snmp = new Snmp(transport);
            transport.listen();

            CommunityTarget<Address> target = createTarget(ip);

            TreeUtils treeUtils = new TreeUtils(snmp, new DefaultPDUFactory());
            List<TreeEvent> events = treeUtils.getSubtree(target, new OID(oid));

            if (events != null) {
                for (TreeEvent event : events) {
                    if (event != null && !event.isError()) {
                        VariableBinding[] varBindings = event.getVariableBindings();
                        if (varBindings != null) {
                            for (VariableBinding vb : varBindings) {
                                String fullOid = vb.getOid().toString();
                                String index = fullOid.substring(fullOid.lastIndexOf('.') + 1);
                                String value = vb.getVariable().toString();
                                result.put(index, value);
                            }
                        }
                    }
                }
            }
            snmp.close();
        } catch (Exception e) {
            System.err.println("❌ SNMP Walk Failed for " + ip + ": " + e.getMessage());
        }
        return result;
    }
}