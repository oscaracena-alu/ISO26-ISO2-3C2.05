package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Sala física de radiodiagnóstico donde se ejecutan las pruebas (CU-ADM-04).
 *
 * <p>La modalidad de la sala debe coincidir con el {@code type} del procedimiento
 * prescrito para que la cita pueda asignarse.</p>
 */
@Entity
@Table(
        name = "diagnostic_rooms",
        uniqueConstraints = @UniqueConstraint(name = "uq_diagnostic_room_code", columnNames = "code"))
public class DiagnosticRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 30)
    private String modality;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RoomStatus status;

    @Column(nullable = false)
    private boolean active;

    protected DiagnosticRoom() {
        // JPA
    }

    public DiagnosticRoom(String code, String name, String modality, RoomStatus status, boolean active) {
        this.code = code;
        this.name = name;
        this.modality = modality;
        this.status = status;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getModality() {
        return modality;
    }

    public void setModality(String modality) {
        this.modality = modality;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
