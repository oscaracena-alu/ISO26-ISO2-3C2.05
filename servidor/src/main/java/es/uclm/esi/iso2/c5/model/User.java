package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.*;

/**
 * Entidad de dominio que representa a un usuario en el sistema.
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
public class User {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_LOCKED = "LOCKED";
    public static final String STATUS_INACTIVE = "INACTIVE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 30)
    private String role; // PATIENT, DOCTOR, ADMISSION, ADMIN

    @Column(nullable = false, length = 20)
    private String accountStatus; // ACTIVE, LOCKED, INACTIVE

    @Column(nullable = false)
    private int failedAttempts;

    public User() {
    }

    public User(String username, String passwordHash, String fullName, String role, String accountStatus) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.accountStatus = accountStatus != null ? accountStatus : STATUS_ACTIVE;
        this.failedAttempts = 0;
    }

    public boolean isAccountActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(this.accountStatus);
    }

    public void incrementFailedAttempts() {
        this.failedAttempts++;
        if (this.failedAttempts >= MAX_FAILED_ATTEMPTS) {
            this.accountStatus = STATUS_LOCKED;
        }
    }

    public void resetFailedAttempts() {
        this.failedAttempts = 0;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(int failedAttempts) {
        this.failedAttempts = failedAttempts;
    }
}
