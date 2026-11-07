package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad de persistencia que almacena el registro auditable de accesos y eventos de seguridad.
 */
@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String eventType;

    @Column(nullable = false)
    private boolean success;

    @Column(length = 255)
    private String details;

    public AuditLog() {
    }

    public AuditLog(String username, String eventType, boolean success, String details) {
        this.timestamp = LocalDateTime.now();
        this.username = username;
        this.eventType = eventType;
        this.success = success;
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }
}
