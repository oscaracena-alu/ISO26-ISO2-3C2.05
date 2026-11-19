
package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.ConstraintViolation;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProcedureValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    @DisplayName("Un ProcedureRequest válido no debe producir errores")
    void testValidProcedureRequest() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                15,
                "No requiere preparación previa.",
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("El nombre no puede estar vacío")
    void testNameCannotBeBlank() {
        ProcedureRequest request = new ProcedureRequest(
                " ",
                "Radiografía convencional",
                15,
                null,
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("name")));
    }

    @Test
    @DisplayName("El tipo no puede estar vacío")
    void testTypeCannotBeBlank() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "",
                15,
                null,
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("type")));
    }

    @Test
    @DisplayName("La duración estimada no puede ser nula")
    void testEstimatedDurationCannotBeNull() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                null,
                null,
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("estimatedDuration")));
    }

    @Test
    @DisplayName("La duración estimada debe ser positiva")
    void testEstimatedDurationMustBePositive() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                0,
                null,
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("estimatedDuration")));
    }

    @Test
    @DisplayName("La duración estimada no puede ser negativa")
    void testEstimatedDurationCannotBeNegative() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                -10,
                null,
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("estimatedDuration")));
    }

    @Test
    @DisplayName("La preparación previa puede ser nula")
    void testPriorPreparationCanBeNull() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                15,
                null,
                false,
                false,
                true
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Los campos booleanos pueden ser false")
    void testBooleanFieldsCanBeFalse() {
        ProcedureRequest request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                15,
                null,
                false,
                false,
                false
        );

        Set<ConstraintViolation<ProcedureRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }
}
