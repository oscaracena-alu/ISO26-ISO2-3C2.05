package es.uclm.esi.iso2.c5.dto;

public class PermissionResponseDTO {

    private Long id;
    private String key;
    private String name;
    private String module;

    public PermissionResponseDTO() {}

    public PermissionResponseDTO(Long id, String key, String name, String module) {
        this.id = id;
        this.key = key;
        this.name = name;
        this.module = module;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }
}
