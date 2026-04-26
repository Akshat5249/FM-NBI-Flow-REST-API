package com.nms.fm.controller;

import com.nms.fm.entity.Fault;
import com.nms.fm.service.FaultService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller exposing the Fault Management NBI Flow API endpoints.
 * All responses are in JSON format.
 */
@RestController
@RequestMapping("/api/faults")
@Tag(name = "Fault Management NBI", description = "Network Fault Management NBI Flow REST API")
public class FaultController {

    private static final Logger log = LoggerFactory.getLogger(FaultController.class);

    private final FaultService faultService;

    public FaultController(FaultService faultService) {
        this.faultService = faultService;
    }

    // ── POST /api/faults ──────────────────────────────────────────────────────

    @Operation(summary = "Log a new fault", description = "Creates and persists a new network fault event")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Fault created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request body")
    })
    @PostMapping
    public ResponseEntity<Fault> logFault(@Valid @RequestBody Fault fault) {
        log.info("[API] POST /api/faults ─ Incoming fault: type={}, severity={}",
                fault.getFaultType(), fault.getSeverity());
        Fault created = faultService.logFault(fault);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ── GET /api/faults ───────────────────────────────────────────────────────

    @Operation(summary = "Get all faults", description = "Retrieve the complete fault log")
    @ApiResponse(responseCode = "200", description = "List of all faults returned")
    @GetMapping
    public ResponseEntity<List<Fault>> getAllFaults() {
        log.info("[API] GET /api/faults ─ Retrieving all faults");
        return ResponseEntity.ok(faultService.getAllFaults());
    }

    // ── GET /api/faults/active ────────────────────────────────────────────────

    @Operation(summary = "Get active faults", description = "Returns only ACTIVE faults")
    @ApiResponse(responseCode = "200", description = "Active faults returned")
    @GetMapping("/active")
    public ResponseEntity<List<Fault>> getActiveFaults() {
        log.info("[API] GET /api/faults/active");
        return ResponseEntity.ok(faultService.getActiveFaults());
    }

    // ── GET /api/faults/summary ───────────────────────────────────────────────

    @Operation(summary = "Get fault summary",
               description = "Returns total count, active count, and count grouped by severity")
    @ApiResponse(responseCode = "200", description = "Summary data returned")
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getFaultSummary() {
        log.info("[API] GET /api/faults/summary");
        return ResponseEntity.ok(faultService.getFaultSummary());
    }

    // ── GET /api/faults/severity/{severity} ───────────────────────────────────

    @Operation(summary = "Filter faults by severity",
               description = "Returns faults matching the given severity level (CRITICAL, MAJOR, MINOR, WARNING)")
    @ApiResponse(responseCode = "200", description = "Filtered faults returned")
    @GetMapping("/severity/{severity}")
    public ResponseEntity<List<Fault>> getFaultsBySeverity(
            @Parameter(description = "Severity level: CRITICAL | MAJOR | MINOR | WARNING")
            @PathVariable String severity) {
        log.info("[API] GET /api/faults/severity/{}", severity);
        return ResponseEntity.ok(faultService.getFaultsBySeverity(severity));
    }

    // ── GET /api/faults/{id} ──────────────────────────────────────────────────

    @Operation(summary = "Get fault by ID", description = "Retrieve a specific fault by its unique ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Fault found"),
        @ApiResponse(responseCode = "404", description = "Fault not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Fault> getFaultById(
            @Parameter(description = "Fault ID") @PathVariable Long id) {
        log.info("[API] GET /api/faults/{}", id);
        return ResponseEntity.ok(faultService.getFaultById(id));
    }

    // ── PUT /api/faults/{id}/clear ────────────────────────────────────────────

    @Operation(summary = "Clear a fault", description = "Marks a fault as CLEARED")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Fault cleared successfully"),
        @ApiResponse(responseCode = "404", description = "Fault not found")
    })
    @PutMapping("/{id}/clear")
    public ResponseEntity<Fault> clearFault(
            @Parameter(description = "Fault ID") @PathVariable Long id) {
        log.info("[API] PUT /api/faults/{}/clear", id);
        return ResponseEntity.ok(faultService.clearFault(id));
    }

    // ── DELETE /api/faults/{id} ───────────────────────────────────────────────

    @Operation(summary = "Delete a fault", description = "Permanently removes a fault record")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Fault deleted"),
        @ApiResponse(responseCode = "404", description = "Fault not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFault(
            @Parameter(description = "Fault ID") @PathVariable Long id) {
        log.info("[API] DELETE /api/faults/{}", id);
        faultService.deleteFault(id);
        return ResponseEntity.noContent().build();
    }
}
