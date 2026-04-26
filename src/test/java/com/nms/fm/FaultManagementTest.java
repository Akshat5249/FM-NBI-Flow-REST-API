package com.nms.fm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nms.fm.entity.Fault;
import com.nms.fm.repository.FaultRepository;
import com.nms.fm.service.FaultService;
import com.nms.fm.exception.FaultNotFoundException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive JUnit 5 integration tests for the Fault Management NBI Flow REST API.
 *
 * Tests cover:
 *  - Service layer: logging, retrieval, clearing, filtering, deletion, summary
 *  - REST layer: all endpoints via MockMvc (201, 200, 204, 404)
 *  - Exception handling: FaultNotFoundException propagation
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Fault Management NBI Flow API — Integration Tests")
class FaultManagementTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private FaultService faultService;
    @Autowired private FaultRepository faultRepository;
    @Autowired private ObjectMapper objectMapper;

    // ── Test Data Factory ─────────────────────────────────────────────────────

    private Fault buildFault(String type, String severity, String source, String status) {
        Fault f = new Fault();
        f.setFaultType(type);
        f.setSeverity(severity);
        f.setSource(source);
        f.setDescription("Test fault: " + type + " on " + source);
        f.setStatus(status);
        f.setTimestamp(LocalDateTime.now());
        return f;
    }

    @BeforeEach
    void cleanUp() {
        faultRepository.deleteAll();
    }

    // =========================================================================
    // SERVICE LAYER TESTS
    // =========================================================================

    // ── Logging a Fault ───────────────────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("Service: Log a new fault — persisted with ACTIVE status")
    void testLogFault_ShouldPersistWithActiveStatus() {
        Fault input = buildFault("Link Down", "CRITICAL", "Router-Core-01", null);
        input.setStatus(null); // let service default it

        Fault saved = faultService.logFault(input);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getFaultType()).isEqualTo("Link Down");
        assertThat(saved.getSeverity()).isEqualTo("CRITICAL");
        assertThat(saved.getSource()).isEqualTo("Router-Core-01");
        assertThat(saved.getStatus()).isEqualTo("ACTIVE");
        assertThat(saved.getTimestamp()).isNotNull();
    }

    @Test
    @Order(2)
    @DisplayName("Service: Log multiple faults — all persisted")
    void testLogMultipleFaults_AllPersisted() {
        faultService.logFault(buildFault("High CPU",        "MAJOR",    "Switch-01", "ACTIVE"));
        faultService.logFault(buildFault("Node Unreachable","CRITICAL",  "Router-02", "ACTIVE"));
        faultService.logFault(buildFault("Packet Loss",     "MINOR",    "OLT-03",    "ACTIVE"));

        assertThat(faultRepository.count()).isEqualTo(3);
    }

    // ── Retrieving All Faults ─────────────────────────────────────────────────

    @Test
    @Order(3)
    @DisplayName("Service: Get all faults — returns complete list")
    void testGetAllFaults_ReturnsAll() {
        faultService.logFault(buildFault("Link Down",  "CRITICAL", "R1", "ACTIVE"));
        faultService.logFault(buildFault("High CPU",   "MAJOR",    "R2", "ACTIVE"));

        List<Fault> all = faultService.getAllFaults();
        assertThat(all).hasSize(2);
    }

    @Test
    @Order(4)
    @DisplayName("Service: Get all faults — empty DB returns empty list")
    void testGetAllFaults_EmptyDatabase() {
        assertThat(faultService.getAllFaults()).isEmpty();
    }

    // ── Get by ID ─────────────────────────────────────────────────────────────

    @Test
    @Order(5)
    @DisplayName("Service: Get fault by valid ID — returns correct fault")
    void testGetFaultById_ValidId() {
        Fault saved = faultService.logFault(buildFault("BGP Drop", "CRITICAL", "PE-09", "ACTIVE"));
        Fault found = faultService.getFaultById(saved.getId());

        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getFaultType()).isEqualTo("BGP Drop");
    }

    @Test
    @Order(6)
    @DisplayName("Service: Get fault by invalid ID — throws FaultNotFoundException")
    void testGetFaultById_InvalidId_ThrowsException() {
        assertThrows(FaultNotFoundException.class, () -> faultService.getFaultById(999_999L));
    }

    // ── Clearing a Fault ──────────────────────────────────────────────────────

    @Test
    @Order(7)
    @DisplayName("Service: Clear a fault — status updated to CLEARED")
    void testClearFault_StatusBecomesCleared() {
        Fault saved  = faultService.logFault(buildFault("Link Down", "MAJOR", "Switch-02", "ACTIVE"));
        Fault cleared = faultService.clearFault(saved.getId());

        assertThat(cleared.getStatus()).isEqualTo("CLEARED");
        assertThat(cleared.getId()).isEqualTo(saved.getId());
    }

    @Test
    @Order(8)
    @DisplayName("Service: Clear a non-existent fault — throws FaultNotFoundException")
    void testClearFault_InvalidId_ThrowsException() {
        assertThrows(FaultNotFoundException.class, () -> faultService.clearFault(999_999L));
    }

    // ── Filtering by Severity ─────────────────────────────────────────────────

    @Test
    @Order(9)
    @DisplayName("Service: Filter by CRITICAL severity — returns only CRITICAL faults")
    void testGetFaultsBySeverity_Critical() {
        faultService.logFault(buildFault("Link Down",    "CRITICAL", "R1", "ACTIVE"));
        faultService.logFault(buildFault("High CPU",     "CRITICAL", "R2", "ACTIVE"));
        faultService.logFault(buildFault("Packet Loss",  "MINOR",    "R3", "ACTIVE"));
        faultService.logFault(buildFault("BGP Drop",     "WARNING",  "R4", "ACTIVE"));

        List<Fault> criticals = faultService.getFaultsBySeverity("CRITICAL");

        assertThat(criticals).hasSize(2);
        criticals.forEach(f -> assertThat(f.getSeverity()).isEqualToIgnoringCase("CRITICAL"));
    }

    @Test
    @Order(10)
    @DisplayName("Service: Filter by severity — case-insensitive match")
    void testGetFaultsBySeverity_CaseInsensitive() {
        faultService.logFault(buildFault("Node Unreachable", "MAJOR", "R1", "ACTIVE"));

        assertThat(faultService.getFaultsBySeverity("major")).hasSize(1);
        assertThat(faultService.getFaultsBySeverity("MAJOR")).hasSize(1);
        assertThat(faultService.getFaultsBySeverity("Major")).hasSize(1);
    }

    // ── Active Faults ─────────────────────────────────────────────────────────

    @Test
    @Order(11)
    @DisplayName("Service: Get active faults — excludes CLEARED faults")
    void testGetActiveFaults_ExcludesCleared() {
        Fault f1 = faultService.logFault(buildFault("Link Down", "CRITICAL", "R1", "ACTIVE"));
        Fault f2 = faultService.logFault(buildFault("High CPU",  "MAJOR",    "R2", "ACTIVE"));
        faultService.clearFault(f2.getId());

        List<Fault> active = faultService.getActiveFaults();
        assertThat(active).hasSize(1);
        assertThat(active.get(0).getId()).isEqualTo(f1.getId());
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Test
    @Order(12)
    @DisplayName("Service: Delete a fault — removed from database")
    void testDeleteFault_RemovedFromDb() {
        Fault saved = faultService.logFault(buildFault("Temp Warning", "WARNING", "Server-07", "ACTIVE"));
        Long id = saved.getId();

        faultService.deleteFault(id);
        assertThat(faultRepository.findById(id)).isEmpty();
    }

    // ── Summary ───────────────────────────────────────────────────────────────

    @Test
    @Order(13)
    @DisplayName("Service: Fault summary — correct counts returned")
    void testGetFaultSummary_CorrectCounts() {
        Fault f1 = faultService.logFault(buildFault("Link Down", "CRITICAL", "R1", "ACTIVE"));
        faultService.logFault(buildFault("High CPU",  "MAJOR",    "R2", "ACTIVE"));
        faultService.clearFault(f1.getId());

        Map<String, Object> summary = faultService.getFaultSummary();

        assertThat(summary.get("totalFaults")).isEqualTo(2L);
        assertThat(summary.get("activeFaults")).isEqualTo(1L);
        assertThat(summary.get("clearedFaults")).isEqualTo(1L);
        assertThat(summary).containsKey("faultsBySeverity");
    }

    // =========================================================================
    // REST LAYER TESTS (MockMvc)
    // =========================================================================

    // ── POST /api/faults ──────────────────────────────────────────────────────

    @Test
    @Order(14)
    @DisplayName("REST: POST /api/faults — 201 Created with fault body")
    void testPostFault_Returns201() throws Exception {
        Fault fault = buildFault("Interface Flapping", "WARNING", "Switch-Dist-03", "ACTIVE");

        mockMvc.perform(post("/api/faults")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fault)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.faultType").value("Interface Flapping"))
                .andExpect(jsonPath("$.severity").value("WARNING"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @Order(15)
    @DisplayName("REST: POST /api/faults — 400 Bad Request for missing required fields")
    void testPostFault_MissingFields_Returns400() throws Exception {
        Fault invalid = new Fault(); // no faultType, severity, or source

        mockMvc.perform(post("/api/faults")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").exists());
    }

    // ── GET /api/faults ───────────────────────────────────────────────────────

    @Test
    @Order(16)
    @DisplayName("REST: GET /api/faults — 200 with list of faults")
    void testGetAllFaults_Returns200() throws Exception {
        faultService.logFault(buildFault("Link Down", "CRITICAL", "R1", "ACTIVE"));
        faultService.logFault(buildFault("High CPU",  "MAJOR",    "R2", "ACTIVE"));

        mockMvc.perform(get("/api/faults"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    // ── GET /api/faults/{id} ──────────────────────────────────────────────────

    @Test
    @Order(17)
    @DisplayName("REST: GET /api/faults/{id} — 200 for existing fault")
    void testGetFaultById_Returns200() throws Exception {
        Fault saved = faultService.logFault(buildFault("BGP Drop", "CRITICAL", "PE-09", "ACTIVE"));

        mockMvc.perform(get("/api/faults/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.faultType").value("BGP Drop"));
    }

    @Test
    @Order(18)
    @DisplayName("REST: GET /api/faults/{id} — 404 for non-existent ID")
    void testGetFaultById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/api/faults/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("999999")));
    }

    // ── PUT /api/faults/{id}/clear ────────────────────────────────────────────

    @Test
    @Order(19)
    @DisplayName("REST: PUT /api/faults/{id}/clear — 200 with CLEARED status")
    void testClearFault_Returns200WithClearedStatus() throws Exception {
        Fault saved = faultService.logFault(buildFault("Packet Loss", "MINOR", "OLT-08", "ACTIVE"));

        mockMvc.perform(put("/api/faults/{id}/clear", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLEARED"))
                .andExpect(jsonPath("$.id").value(saved.getId()));
    }

    @Test
    @Order(20)
    @DisplayName("REST: PUT /api/faults/{id}/clear — 404 for non-existent ID")
    void testClearFault_NotFound_Returns404() throws Exception {
        mockMvc.perform(put("/api/faults/999999/clear"))
                .andExpect(status().isNotFound());
    }

    // ── DELETE /api/faults/{id} ───────────────────────────────────────────────

    @Test
    @Order(21)
    @DisplayName("REST: DELETE /api/faults/{id} — 204 No Content")
    void testDeleteFault_Returns204() throws Exception {
        Fault saved = faultService.logFault(buildFault("Power Failure", "CRITICAL", "Server-07", "ACTIVE"));

        mockMvc.perform(delete("/api/faults/{id}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(faultRepository.findById(saved.getId())).isEmpty();
    }

    // ── GET /api/faults/active ────────────────────────────────────────────────

    @Test
    @Order(22)
    @DisplayName("REST: GET /api/faults/active — returns only ACTIVE faults")
    void testGetActiveFaults_Returns200() throws Exception {
        Fault f1 = faultService.logFault(buildFault("Link Down", "CRITICAL", "R1", "ACTIVE"));
        Fault f2 = faultService.logFault(buildFault("High CPU",  "MAJOR",    "R2", "ACTIVE"));
        faultService.clearFault(f2.getId());

        mockMvc.perform(get("/api/faults/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    // ── GET /api/faults/severity/{severity} ───────────────────────────────────

    @Test
    @Order(23)
    @DisplayName("REST: GET /api/faults/severity/{severity} — filtered results")
    void testGetFaultsBySeverity_Returns200Filtered() throws Exception {
        faultService.logFault(buildFault("Link Down",   "CRITICAL", "R1", "ACTIVE"));
        faultService.logFault(buildFault("High CPU",    "CRITICAL", "R2", "ACTIVE"));
        faultService.logFault(buildFault("Packet Loss", "MINOR",    "R3", "ACTIVE"));

        mockMvc.perform(get("/api/faults/severity/CRITICAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].severity").value("CRITICAL"))
                .andExpect(jsonPath("$[1].severity").value("CRITICAL"));
    }

    // ── GET /api/faults/summary ───────────────────────────────────────────────

    @Test
    @Order(24)
    @DisplayName("REST: GET /api/faults/summary — summary JSON structure")
    void testGetFaultSummary_Returns200WithCorrectStructure() throws Exception {
        Fault f = faultService.logFault(buildFault("STP Change", "WARNING", "Switch-04", "ACTIVE"));
        faultService.clearFault(f.getId());
        faultService.logFault(buildFault("BGP Drop", "CRITICAL", "PE-09", "ACTIVE"));

        mockMvc.perform(get("/api/faults/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFaults").value(2))
                .andExpect(jsonPath("$.activeFaults").value(1))
                .andExpect(jsonPath("$.clearedFaults").value(1))
                .andExpect(jsonPath("$.faultsBySeverity").exists());
    }
}
