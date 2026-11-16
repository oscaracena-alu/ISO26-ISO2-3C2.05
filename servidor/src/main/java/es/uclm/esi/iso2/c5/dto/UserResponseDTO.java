package es.uclm.esi.iso2.c5.dto;

public class UserResponseDTO {

    private Long id;
    private String username;
    private String email;
    private boolean active;
    private Long roleId;
    private String roleName;

    public UserResponseDTO() {}

    public UserResponseDTO(Long id, String username, String email, boolean active, Long roleId, String roleName) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.active = active;
        this.roleId = roleId;
        this.roleName = roleName;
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }
}
