package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.Patient;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO de respuesta detallada con la ficha completa del paciente.
 */
public class PatientDetailResponseDTO {

    private Long id;
    private String dni;
    private String sip;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String gender;
    private String phone;
    private String email;
    private String address;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public PatientDetailResponseDTO() {
    }

    public PatientDetailResponseDTO(Patient patient) {
        this.id = patient.getId();
        this.dni = patient.getDni();
        this.sip = patient.getSip();
        this.firstName = patient.getFirstName();
        this.lastName = patient.getLastName();
        this.birthDate = patient.getBirthDate();
        this.gender = patient.getGender();
        this.phone = patient.getPhone();
        this.email = patient.getEmail();
        this.address = patient.getAddress();
        this.active = patient.isActive();
        this.createdAt = patient.getCreatedAt();
        this.updatedAt = patient.getUpdatedAt();
    }

    public Long getId() { return id; }
    public String getDni() { return dni; }
    public String getSip() { return sip; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getGender() { return gender; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
