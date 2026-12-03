package es.uclm.esi.iso2.c5.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import es.uclm.esi.iso2.c5.model.Patient;

public class PatientResponse {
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

    public PatientResponse(Patient p) {
        this.id = p.getId();
        this.dni = p.getDni();
        this.sip = p.getSip();
        this.firstName = p.getFirstName();
        this.lastName = p.getLastName();
        this.birthDate = p.getBirthDate();
        this.gender = p.getGender();
        this.phone = p.getPhone();
        this.email = p.getEmail();
        this.address = p.getAddress();
        this.active = p.isActive();
        this.createdAt = p.getCreatedAt();
    }

    // Getters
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
}