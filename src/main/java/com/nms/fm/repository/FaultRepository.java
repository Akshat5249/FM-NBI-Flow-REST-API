package com.nms.fm.repository;

import com.nms.fm.entity.Fault;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Spring Data JPA Repository for Fault entities.
 * Provides CRUD operations plus custom queries.
 */
@Repository
public interface FaultRepository extends JpaRepository<Fault, Long> {

    /**
     * Retrieve all faults with ACTIVE status.
     */
    List<Fault> findByStatus(String status);

    /**
     * Retrieve all faults matching a specific severity (case-insensitive).
     */
    List<Fault> findBySeverityIgnoreCase(String severity);

    /**
     * Count faults by status.
     */
    long countByStatus(String status);

    /**
     * Count faults by severity.
     */
    long countBySeverityIgnoreCase(String severity);

    /**
     * Return fault count grouped by severity.
     * Returns a list of [severity, count] object arrays.
     */
    @Query("SELECT f.severity, COUNT(f) FROM Fault f GROUP BY f.severity")
    List<Object[]> countGroupedBySeverity();
}
