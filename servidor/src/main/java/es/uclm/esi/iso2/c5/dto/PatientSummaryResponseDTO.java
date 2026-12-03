package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.Patient;

import java.time.LocalDate;

/**
 * DTO de respuesta resumida para listados y tablas de búsqueda de pacientes.
 */
public class PatientSummaryResponseDTO {

    private Long id;
    private String dni;
    private String sip;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String gender;
    private String phone;
    private boolean active;

    public PatientSummaryResponseDTO() {
    }

    public PatientSummaryResponseDTO(Patient patient) {
        this.id = patient.getId();
        this.dni = patient.getDni();
        this.sip = patient.getSip();
        this.firstName = patient.getFirstName();
        this.lastName = patient.getLastName();
        this.birthDate = patient.getBirthDate();
        this.gender = patient.getGender();
        this.phone = patient.getPhone();
        this.active = patient.isActive();
    }

    public Long getId() { return id; }
    public String getDni() { return dni; }
    public String getSip() { return sip; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getGender() { return gender; }
    public String getPhone() { return phone; }
    public boolean isActive() { return active; }
}
