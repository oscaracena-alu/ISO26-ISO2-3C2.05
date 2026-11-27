package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "patients")
public class Patient extends User {

    public static final String ROLE_PATIENT = "PATIENT";

    @Column(name = "dni_or_sip", nullable = false, unique = true, length = 20)
    private String dniOrSip;

    @Column(name = "phone", length = 20)
    private String phone;

    public Patient() {
        super();
        setRole(ROLE_PATIENT);
        setAccountStatus(STATUS_ACTIVE);
    }

    public Patient(String username, String passwordHash, String fullName,
                   String accountStatus, String dniOrSip, String phone) {
        super(username, passwordHash, fullName, ROLE_PATIENT,
                accountStatus != null ? accountStatus : STATUS_ACTIVE);
        this.dniOrSip = dniOrSip;
        this.phone = phone;
    }

    public String getDniOrSip() {
        return dniOrSip;
    }

    public void setDniOrSip(String dniOrSip) {
        this.dniOrSip = dniOrSip;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}