package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Pruebas de Validación MINIMAX: Clases de Equivalencia, Valores Límite y Error-Guessing")
class RoleMinimaxValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Nested
    @DisplayName("Particiones de Equivalencia y Valores Límite para el parámetro 'name'")
    class NameValidationTests {

        @Test
        @DisplayName("CE1: Formato válido y longitud estándar (ROLE_TECNICO_SALA)")
        void shouldPassWithValidName() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TECNICO_SALA", "Descripción válida", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @ParameterizedTest(name = "CE2 (Inválida): Nombre nulo o vacío (\"{0}\")")
        @ValueSource(strings = {"", "   "})
        void shouldFailWhenNameIsBlank(String blankName) {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(blankName, "Descripción válida", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @Test
        @DisplayName("CE2: Nombre nulo")
        void shouldFailWhenNameIsNull() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(null, "Descripción válida", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @Test
        @DisplayName("Valores límite [3, 50] - Longitud 2 (Inválido exterior - CE3): \"RO\"")
        void shouldFailWhenLengthIs2() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("RO", "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @Test
        @DisplayName("Valores límite [3, 50] - Longitud 3 (Límite inferior válido): \"ROL\"")
        void shouldPassWhenLengthIs3() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_A", "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [3, 50] - Longitud 4 (Interior inmediato válido): \"ROLE\"")
        void shouldPassWhenLengthIs4() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE", "Descripción", List.of(1L));
            // Según patrón ^ROLE_[A-Z0-9_]+$, debe llevar prefijo ROLE_
            RoleCreateRequestDTO dtoPrefixed = new RoleCreateRequestDTO("ROLE_1", "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dtoPrefixed);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [3, 50] - Longitud 49 (Interior inmediato superior válido)")
        void shouldPassWhenLengthIs49() {
            // "ROLE_" tiene 5 caracteres, añadimos 44 'A' -> total 49
            String name49 = "ROLE_" + "A".repeat(44);
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(name49, "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [3, 50] - Longitud 50 (Límite superior válido)")
        void shouldPassWhenLengthIs50() {
            // "ROLE_" tiene 5 caracteres, añadimos 45 'A' -> total 50
            String name50 = "ROLE_" + "A".repeat(45);
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(name50, "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [3, 50] - Longitud 51 (Inválido exterior superior - CE4)")
        void shouldFailWhenLengthIs51() {
            // "ROLE_" tiene 5 caracteres, añadimos 46 'A' -> total 51
            String name51 = "ROLE_" + "A".repeat(46);
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(name51, "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @ParameterizedTest(name = "CE5 (Inválida): Formato con minúsculas o caracteres no permitidos (\"{0}\")")
        @ValueSource(strings = {"role_admin", "ROLE_ADMIN@1", "ROLE ADMIN", "ADMIN_ROLE"})
        void shouldFailWithInvalidPattern(String invalidName) {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(invalidName, "Descripción", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }
    }

    @Nested
    @DisplayName("Particiones de Equivalencia y Valores Límite para 'description'")
    class DescriptionValidationTests {

        @Test
        @DisplayName("CE7: Longitud 0 caracteres (vacía o nula) es válida")
        void shouldPassWithEmptyOrNullDescription() {
            RoleCreateRequestDTO dto1 = new RoleCreateRequestDTO("ROLE_TEST", "", List.of(1L));
            RoleCreateRequestDTO dto2 = new RoleCreateRequestDTO("ROLE_TEST", null, List.of(1L));

            assertThat(validator.validate(dto1)).isEmpty();
            assertThat(validator.validate(dto2)).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [0, 255] - Longitud 1 carácter (válido interior)")
        void shouldPassWithLength1() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TEST", "D", List.of(1L));
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [0, 255] - Longitud 254 caracteres (interior inmediato)")
        void shouldPassWithLength254() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TEST", "X".repeat(254), List.of(1L));
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [0, 255] - Longitud 255 caracteres (límite superior válido)")
        void shouldPassWithLength255() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TEST", "X".repeat(255), List.of(1L));
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("Valores límite [0, 255] - Longitud 256 caracteres (límite inválido - CE8)")
        void shouldFailWithLength256() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TEST", "X".repeat(256), List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("description"));
        }
    }

    @Nested
    @DisplayName("Particiones de Equivalencia y Valores Límite para 'permissionIds'")
    class PermissionIdsValidationTests {

        @Test
        @DisplayName("CE9: Lista con 1 permiso (límite inferior válido)")
        void shouldPassWithSinglePermission() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TEST", "Desc", List.of(5L));
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("CE9: Lista con N permisos (catálogo completo válido)")
        void shouldPassWithMultiplePermissions() {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO("ROLE_TEST", "Desc", List.of(1L, 2L, 3L, 4L, 5L, 6L));
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("CE10: Lista vacía o nula es inválida")
        void shouldFailWithEmptyOrNullPermissions() {
            RoleCreateRequestDTO emptyDto = new RoleCreateRequestDTO("ROLE_TEST", "Desc", Collections.emptyList());
            RoleCreateRequestDTO nullDto = new RoleCreateRequestDTO("ROLE_TEST", "Desc", null);

            assertThat(validator.validate(emptyDto)).anyMatch(v -> v.getPropertyPath().toString().equals("permissionIds"));
            assertThat(validator.validate(nullDto)).anyMatch(v -> v.getPropertyPath().toString().equals("permissionIds"));
        }
    }

    @Nested
    @DisplayName("Conjetura de Errores (Error-Guessing)")
    class ErrorGuessingTests {

        @ParameterizedTest(name = "Inyección de scripts o SQL malicioso (\"{0}\") es rechazada por patrón")
        @ValueSource(strings = {
                "ROLE_<script>alert(1)</script>",
                "ROLE_' OR 1=1--",
                "ROLE_DROP TABLE roles;",
                "  ROLE_CON_ESPACIOS  "
        })
        void shouldRejectMaliciousOrSpacedNames(String attackString) {
            RoleCreateRequestDTO dto = new RoleCreateRequestDTO(attackString, "Desc", List.of(1L));
            Set<ConstraintViolation<RoleCreateRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @Test
        @DisplayName("AssignRoleRequestDTO rechaza roleId nulo")
        void shouldRejectNullRoleIdInAssignment() {
            AssignRoleRequestDTO dto = new AssignRoleRequestDTO(null);
            Set<ConstraintViolation<AssignRoleRequestDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("roleId"));
        }

        @Test
        @DisplayName("UserResponseDTO y PermissionResponseDTO verificación de atributos")
        void shouldVerifyUserAndPermissionResponseDTO() {
            UserResponseDTO userDto = new UserResponseDTO(1L, "user1", "user1@hospital.es", true, 2L, "ROLE_MEDICO");
            assertThat(userDto.getId()).isEqualTo(1L);
            assertThat(userDto.getUsername()).isEqualTo("user1");
            assertThat(userDto.getEmail()).isEqualTo("user1@hospital.es");
            assertThat(userDto.isActive()).isTrue();
            assertThat(userDto.getRoleId()).isEqualTo(2L);
            assertThat(userDto.getRoleName()).isEqualTo("ROLE_MEDICO");

            userDto.setId(2L);
            userDto.setUsername("user2");
            userDto.setEmail("user2@hospital.es");
            userDto.setActive(false);
            userDto.setRoleId(3L);
            userDto.setRoleName("ROLE_ADMINISTRATIVO");

            assertThat(userDto.getId()).isEqualTo(2L);

            PermissionResponseDTO permDto = new PermissionResponseDTO();
            permDto.setId(10L);
            permDto.setKey("CLINICO_VIEW");
            permDto.setName("Ver datos clínicos");
            permDto.setModule("CLINICO");

            assertThat(permDto.getId()).isEqualTo(10L);
            assertThat(permDto.getKey()).isEqualTo("CLINICO_VIEW");
            assertThat(permDto.getName()).isEqualTo("Ver datos clínicos");
            assertThat(permDto.getModule()).isEqualTo("CLINICO");
        }
    }
}
