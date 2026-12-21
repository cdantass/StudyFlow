package com.studyflow.AI.dto;

import com.studyflow.AI.dto.StudyMaterials.RegisterMaterial;
import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.dto.users.RegisterRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static <T> Set<String> messages(T dto) {
        Set<ConstraintViolation<T>> violations = validator.validate(dto);
        return violations.stream().map(ConstraintViolation::getMessage)
                .collect(java.util.stream.Collectors.toSet());
    }

    // ---------- RegisterRequest ----------

    @Test
    @DisplayName("RegisterRequest: dados válidos não geram violações")
    void registerRequest_valid() {
        assertThat(validator.validate(new RegisterRequest("Ana", "ana@email.com", "12345678"))).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("RegisterRequest: nome em branco é inválido")
    void registerRequest_blankName(String name) {
        assertThat(messages(new RegisterRequest(name, "ana@email.com", "12345678")))
                .contains("Name is required");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("RegisterRequest: e-mail em branco é inválido")
    void registerRequest_blankEmail(String email) {
        assertThat(messages(new RegisterRequest("Ana", email, "12345678")))
                .contains("Email is required");
    }

    @ParameterizedTest
    @ValueSource(strings = {"semarroba", "ana@", "@email.com"})
    @DisplayName("RegisterRequest: e-mail com formato inválido")
    void registerRequest_invalidEmail(String email) {
        assertThat(messages(new RegisterRequest("Ana", email, "12345678")))
                .contains("Invalid Email");
    }

    @Test
    @DisplayName("RegisterRequest: senha com menos de 8 caracteres é inválida")
    void registerRequest_shortPassword() {
        assertThat(messages(new RegisterRequest("Ana", "ana@email.com", "1234567")))
                .contains("Password must be between 8 and 72 characters");
    }

    @Test
    @DisplayName("RegisterRequest: senha com exatamente 8 caracteres é válida")
    void registerRequest_passwordBoundary() {
        assertThat(validator.validate(new RegisterRequest("Ana", "ana@email.com", "12345678"))).isEmpty();
    }

    @Test
    @DisplayName("RegisterRequest: senha em branco é inválida")
    void registerRequest_blankPassword() {
        assertThat(messages(new RegisterRequest("Ana", "ana@email.com", "")))
                .contains("Password is required");
    }

    // ---------- RegisterSubject / UpdateSubject ----------

    @Test
    @DisplayName("RegisterSubject: título válido")
    void registerSubject_valid() {
        assertThat(validator.validate(new RegisterSubject("Matemática"))).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("RegisterSubject: título em branco é inválido")
    void registerSubject_blankTitle(String title) {
        assertThat(messages(new RegisterSubject(title))).containsExactly("Title is required");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("UpdateSubject: título em branco é inválido")
    void updateSubject_blankTitle(String title) {
        assertThat(messages(new UpdateSubject(title))).containsExactly("Title is required");
    }

    @Test
    @DisplayName("UpdateSubject: título válido")
    void updateSubject_valid() {
        assertThat(validator.validate(new UpdateSubject("Novo título"))).isEmpty();
    }

    // ---------- RegisterMaterial ----------

    @Test
    @DisplayName("RegisterMaterial: todos os campos obrigatórios")
    void registerMaterial_allRequired() {
        assertThat(messages(new RegisterMaterial("", "", "")))
                .containsExactlyInAnyOrder(
                        "FileName is required",
                        "FilePath is required",
                        "ContentType is required");
    }

    @Test
    @DisplayName("RegisterMaterial: dados válidos")
    void registerMaterial_valid() {
        assertThat(validator.validate(
                new RegisterMaterial("aula.pdf", "uploads/aula.pdf", "application/pdf"))).isEmpty();
    }
}