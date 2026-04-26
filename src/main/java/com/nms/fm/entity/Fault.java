package com.nms.fm.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * JPA Entity representing a Network Fault event in the Fault Management System.
 * Stored in the H2 in-memory database.
 */
@Entity
@Table(name = "faults")
public class Fault {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Fault type must not be blank")
    @Column(nullable = false)
    private String faultType;

    @NotBlank(message = "Severity must not be blank")
    @Column(nullable = false)
    private String severity;

    @NotBlank(message = "Source must not be blank")
    @Column(nullable = false)
    private String source;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String status;  // "ACTIVE" or "CLEARED"

    @Column(nullable = false)
    private LocalDateTime timestamp;

    // ── Constructors ──────────────────────────────────────────────────────────

    public Fault() {}

    public Fault(String faultType, String severity, String source,
                 String description, String status, LocalDateTime timestamp) {
        this.faultType   = faultType;
        this.severity    = severity;
        this.source      = source;
        this.description = description;
        this.status      = status;
        this.timestamp   = timestamp;
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @PrePersist
    protected void onCreate() {
        if (this.timestamp == null) {
            this.timestamp = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = "ACTIVE";
        }
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFaultType() { return faultType; }
    public void setFaultType(String faultType) { this.faultType = faultType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "Fault{id=" + id +
                ", faultType='" + faultType + '\'' +
                ", severity='" + severity + '\'' +
                ", source='" + source + '\'' +
                ", status='" + status + '\'' +
                ", timestamp=" + timestamp + '}';
    }
}
