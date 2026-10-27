package com.studyflow.AI.entity;

import com.studyflow.AI.chat.ChatMessage;
import com.studyflow.AI.chat.ChatSession;
import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.users.RegisterRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EntityTest {

    @Test
    @DisplayName("User(RegisterRequest): copia os campos e inicia ativo")
    void user_fromRegisterRequest() {
        User user = new User(new RegisterRequest("Ana", "ana@email.com", "123456"));

        assertThat(user.getName()).isEqualTo("Ana");
        assertThat(user.getEmail()).isEqualTo("ana@email.com");
        assertThat(user.getPassword()).isEqualTo("123456");
        assertThat(user.getActive()).isTrue();
        assertThat(user.getId()).isNull();
    }

    @Test
    @DisplayName("User: igualdade é baseada apenas no id")
    void user_equalsById() {
        User a = new User(1L, "Ana", "a@email.com", "123456", true);
        User b = new User(1L, "Outro", "b@email.com", "654321", false);
        User c = new User(2L, "Ana", "a@email.com", "123456", true);

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(c);
    }

    @Test
    @DisplayName("Subject(RegisterSubject, User): define título e usuário")
    void subject_fromDto() {
        User user = new User(1L, "Ana", "ana@email.com", "123456", true);

        Subject subject = new Subject(new RegisterSubject("Matemática"), user);

        assertThat(subject.getTitle()).isEqualTo("Matemática");
        // Se este assert falhar, confira o construtor de Subject: `this.user = this.user;`
        assertThat(subject.getUser()).isSameAs(user);
    }

    @Test
    @DisplayName("StudyMaterial: construtor preenche os campos e a data de upload")
    void studyMaterial_constructor() {
        Subject subject = new Subject();

        StudyMaterial material = new StudyMaterial(
                subject, "aula.pdf", "uploads/aula.pdf", "application/pdf", "texto");

        assertThat(material.getSubject()).isSameAs(subject);
        assertThat(material.getFileName()).isEqualTo("aula.pdf");
        assertThat(material.getFilePath()).isEqualTo("uploads/aula.pdf");
        assertThat(material.getContentType()).isEqualTo("application/pdf");
        assertThat(material.getExtractedText()).isEqualTo("texto");
        assertThat(material.getUploadDate()).isNotNull();
    }

    @Test
    @DisplayName("Summary: construtor preenche material, conteúdo e data de criação")
    void summary_constructor() {
        StudyMaterial material = new StudyMaterial();

        Summary summary = new Summary(material, "Resumo");

        assertThat(summary.getStudyMaterial()).isSameAs(material);
        assertThat(summary.getContent()).isEqualTo("Resumo");
        assertThat(summary.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("ChatSession: construtor define a disciplina e a data de criação")
    void chatSession_constructor() {
        Subject subject = new Subject();

        ChatSession session = new ChatSession(subject);

        assertThat(session.getSubject()).isSameAs(subject);
        assertThat(session.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("ChatMessage: construtor define sessão, papel, conteúdo e data")
    void chatMessage_constructor() {
        ChatSession session = new ChatSession(new Subject());

        ChatMessage message = new ChatMessage(session, "USER", "Oi");

        assertThat(message.getSession()).isSameAs(session);
        assertThat(message.getRole()).isEqualTo("USER");
        assertThat(message.getContent()).isEqualTo("Oi");
        assertThat(message.getCreatedAt()).isNotNull();
    }
}