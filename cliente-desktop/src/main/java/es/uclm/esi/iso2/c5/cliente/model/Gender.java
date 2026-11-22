package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Géneros seleccionables en el alta de paciente.
 *
 * {@link #code()} es el valor que se envía al servidor en el campo
 * {@code gender} y {@link #label()} el texto que ve el usuario.
 *
 * NOTA: los códigos deben coincidir con los que valida el servidor. Si el
 * contrato de {@code POST /api/v1/patients} usa otros valores, este es el único
 * lugar donde hay que cambiarlos.
 */
public enum Gender {

    FEMALE("Femenino"),
    MALE("Masculino"),
    OTHER("Otro");

    private final String label;

    Gender(String label) {
        this.label = label;
    }

    public String code() {
        return name();
    }

    public String label() {
        return label;
    }
}
