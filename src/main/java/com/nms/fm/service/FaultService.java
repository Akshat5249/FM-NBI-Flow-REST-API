package com.nms.fm.service;

import com.nms.fm.entity.Fault;
import com.nms.fm.exception.FaultNotFoundException;
import com.nms.fm.repository.FaultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer encapsulating all Fault Management business logic.
 * Sits between FaultController and FaultRepository.
 */
@Service
@Transactional
public class FaultService {

    private static final Logger log = LoggerFactory.getLogger(FaultService.class);

    private final FaultRepository faultRepository;

    public FaultService(FaultRepository faultRepository) {
        this.faultRepository = faultRepository;
    }

    // ── Create ────────────────────────────────────────────────────────────────

    /**
     * Persist a new fault. Status defaults to ACTIVE if not provided.
     */
    public Fault logFault(Fault fault) {
        if (fault.getStatus() == null || fault.getStatus().isBlank()) {
            fault.setStatus("ACTIVE");
        }
        if (fault.getTimestamp() == null) {
            fault.setTimestamp(LocalDateTime.now());
        }
        Fault saved = faultRepository.save(fault);
        log.info("[FM-NBI] New fault logged ─ ID={} | Type={} | Severity={} | Source={}",
                saved.getId(), saved.getFaultType(), saved.getSeverity(), saved.getSource());
        return saved;
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    /**
     * Retrieve all fault records.
     */
    @Transactional(readOnly = true)
    public List<Fault> getAllFaults() {
        List<Fault> faults = faultRepository.findAll();
        log.debug("[FM-NBI] Fetched {} fault(s) from database", faults.size());
        return faults;
    }

    /**
     * Retrieve a single fault by ID; throws FaultNotFoundException if absent.
     */
    @Transactional(readOnly = true)
    public Fault getFaultById(Long id) {
        return faultRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("[FM-NBI] Fault lookup failed ─ ID={} not found", id);
                    return new FaultNotFoundException(id);
                });
    }

    /**
     * Retrieve all ACTIVE faults.
     */
    @Transactional(readOnly = true)
    public List<Fault> getActiveFaults() {
        List<Fault> active = faultRepository.findByStatus("ACTIVE");
        log.debug("[FM-NBI] Active fault count: {}", active.size());
        return active;
    }

    /**
     * Retrieve faults filtered by severity.
     */
    @Transactional(readOnly = true)
    public List<Fault> getFaultsBySeverity(String severity) {
        List<Fault> result = faultRepository.findBySeverityIgnoreCase(severity);
        log.debug("[FM-NBI] Faults with severity '{}': {}", severity, result.size());
        return result;
    }

    // ── Update ────────────────────────────────────────────────────────────────

    /**
     * Mark a fault as CLEARED.
     */
    public Fault clearFault(Long id) {
        Fault fault = getFaultById(id);
        fault.setStatus("CLEARED");
        Fault updated = faultRepository.save(fault);
        log.info("[FM-NBI] Fault CLEARED ─ ID={} | Type={} | Source={}",
                updated.getId(), updated.getFaultType(), updated.getSource());
        return updated;
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    /**
     * Delete a fault by ID.
     */
    public void deleteFault(Long id) {
        Fault fault = getFaultById(id); // ensures it exists first
        faultRepository.delete(fault);
        log.info("[FM-NBI] Fault DELETED ─ ID={}", id);
    }

    // ── Summary ───────────────────────────────────────────────────────────────

    /**
     * Build a summary map: total count, active count, count-by-severity.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getFaultSummary() {
        long total  = faultRepository.count();
        long active = faultRepository.countByStatus("ACTIVE");

        Map<String, Long> bySeverity = new LinkedHashMap<>();
        faultRepository.countGroupedBySeverity()
                .forEach(row -> bySeverity.put((String) row[0], (Long) row[1]));

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalFaults",  total);
        summary.put("activeFaults", active);
        summary.put("clearedFaults", total - active);
        summary.put("faultsBySeverity", bySeverity);

        log.info("[FM-NBI] Summary generated ─ Total={} | Active={} | BySeverity={}",
                total, active, bySeverity);
        return summary;
    }
}
