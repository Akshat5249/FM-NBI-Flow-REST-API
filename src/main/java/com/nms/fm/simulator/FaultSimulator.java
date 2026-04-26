package com.nms.fm.simulator;

import com.nms.fm.entity.Fault;
import com.nms.fm.service.FaultService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * FaultSimulator — automatically generates random fault events every 30 seconds.
 * Simulates real-world network fault ingestion into the FM system.
 */
@Component
public class FaultSimulator {

    private static final Logger log = LoggerFactory.getLogger(FaultSimulator.class);

    private static final List<String> FAULT_TYPES = List.of(
            "Link Down",
            "High CPU",
            "Node Unreachable",
            "Memory Exhaustion",
            "Packet Loss",
            "BGP Session Drop",
            "Interface Flapping",
            "Power Supply Failure",
            "Temperature Warning",
            "STP Topology Change"
    );

    private static final List<String> SEVERITIES = List.of(
            "CRITICAL",
            "MAJOR",
            "MINOR",
            "WARNING"
    );

    private static final List<String> SOURCES = List.of(
            "Router-Core-01",
            "Router-Edge-02",
            "Switch-Dist-03",
            "Switch-Access-04",
            "Firewall-DMZ-05",
            "LoadBalancer-06",
            "Server-Node-07",
            "OLT-Metro-08",
            "PE-Router-09",
            "MPLS-Hub-10"
    );

    private final FaultService faultService;
    private final Random random = new Random();

    public FaultSimulator(FaultService faultService) {
        this.faultService = faultService;
    }

    /**
     * Scheduled task: generates one random fault every 30 seconds.
     * Initial delay of 5 seconds to allow the application to fully start.
     */
    @Scheduled(initialDelay = 5_000, fixedRate = 30_000)
    public void generateRandomFault() {
        String faultType = FAULT_TYPES.get(random.nextInt(FAULT_TYPES.size()));
        String severity  = SEVERITIES.get(random.nextInt(SEVERITIES.size()));
        String source    = SOURCES.get(random.nextInt(SOURCES.size()));

        Fault fault = new Fault();
        fault.setFaultType(faultType);
        fault.setSeverity(severity);
        fault.setSource(source);
        fault.setDescription("[AUTO-SIM] Simulated fault: " + faultType +
                " detected on " + source + " at " + LocalDateTime.now());
        fault.setStatus("ACTIVE");
        fault.setTimestamp(LocalDateTime.now());

        Fault saved = faultService.logFault(fault);
        log.info("╔═══════════════════════════════════════════════════╗");
        log.info("║  [SIMULATOR] New fault auto-generated             ║");
        log.info("║  ID       : {}",      saved.getId());
        log.info("║  Type     : {}",      saved.getFaultType());
        log.info("║  Severity : {}",      saved.getSeverity());
        log.info("║  Source   : {}",      saved.getSource());
        log.info("║  Time     : {}",      saved.getTimestamp());
        log.info("╚═══════════════════════════════════════════════════╝");
    }
}
