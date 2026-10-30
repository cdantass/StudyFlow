# 🚀 StudyFlow AI

StudyFlow AI é uma plataforma inteligente de estudos desenvolvida para transformar materiais de estudo em conhecimento acessível por meio de Inteligência Artificial.

A aplicação permite organizar disciplinas, enviar materiais em PDF, gerar resumos automaticamente, conversar com os conteúdos através de RAG (Retrieval-Augmented Generation) e recuperar informações relevantes utilizando busca semântica e embeddings.

---

# ✨ Funcionalidades

## 📚 Gestão de Estudos

- Cadastro de usuários
- Cadastro de disciplinas (Subjects)
- Organização de materiais por disciplina

## 📄 Upload de Materiais

- Upload de PDFs
- Armazenamento de materiais
- Extração automática de texto com PDFBox

## 🤖 Inteligência Artificial

- Geração automática de resumos
- Chat baseado em IA
- Integração com Ollama
- Utilização do modelo Llama

## 🔍 RAG (Retrieval-Augmented Generation)

- Extração de texto dos PDFs
- Divisão automática em chunks
- Geração de embeddings
- Busca semântica
- Respostas baseadas no conteúdo dos materiais enviados

## ✅ Qualidade

- Testes unitários
- Validações com Jakarta Validation
- Tratamento global de exceções
- Documentação com Swagger/OpenAPI

---

# 🏗️ Arquitetura

```text
User
 │
 └── Subject
        │
        ├── StudyMaterial
        │       │
        │       ├── ExtractedText
        │       ├── MaterialChunk
        │       └── Embeddings
        │
        ├── Summary
        │
        └── Chat
```

---

# 🛠️ Tecnologias

## Backend

- Java 25
- Spring Boot
- Spring Data JPA
- Hibernate
- Maven
- Lombok
- Jakarta Validation

## Banco de Dados

- PostgreSQL
- Flyway

## Inteligência Artificial

- Ollama
- Llama 3.1
- Nomic Embed Text

## Processamento de Arquivos

- Apache PDFBox

## Observabilidade (Roadmap)

- OpenTelemetry
- Grafana

## Documentação

- Swagger
- OpenAPI

## Testes

- JUnit 5
- Mockito
- AssertJ

---

# 📂 Estrutura do Projeto

```text
com.studyflow.AI
│
├── controller
├── service
├── repository
├── entity
├── dto
├── ia
├── infra
│   ├── exception
│   └── config
│
└── springdoc
```

---

# 🗃️ Modelo de Dados

## User

Representa o usuário da plataforma.

```text
User
 └── Subjects
```

---

## Subject

Representa uma disciplina ou tema de estudo.

Exemplos:

- Java
- Spring Boot
- Banco de Dados
- IA Generativa

```text
Subject
 └── StudyMaterials
```

---

## StudyMaterial

Representa o material enviado pelo usuário.

Campos principais:

- Nome do arquivo
- Tipo
- Caminho
- Data de upload
- Texto extraído

---

## Summary

Resumo gerado automaticamente pela IA.

```text
StudyMaterial
 └── Summary
```

---

## MaterialChunk

Fragmentos do texto extraído utilizados para:

- Embeddings
- Busca semântica
- RAG

```text
StudyMaterial
 └── MaterialChunks
```

---

# 🔄 Fluxo de Upload

```text
PDF
 ↓
Upload
 ↓
PDFBox
 ↓
Extração de Texto
 ↓
Chunking
 ↓
Embeddings
 ↓
Banco de Dados
```

---

# 🧠 Fluxo de Resumos

```text
Material
 ↓
Texto Extraído
 ↓
Llama 3.1
 ↓
Summary
```

---

# 🔎 Fluxo do RAG

```text
Pergunta
 ↓
Embedding da Pergunta
 ↓
Busca Semântica
 ↓
Chunks Mais Relevantes
 ↓
Contexto
 ↓
LLM
 ↓
Resposta
```

---

# 📡 Principais Endpoints

## Usuários

```http
POST /users
GET  /users
GET  /users/{id}
DELETE /users/{id}
```

---

## Subjects

```http
POST   /users/{userId}/subjects
GET    /users/{userId}/subjects
GET    /users/{userId}/subjects/{subjectId}
PUT    /users/{userId}/subjects/{subjectId}
DELETE /users/{userId}/subjects/{subjectId}
```

---

## Materiais

```http
POST   /users/{userId}/subjects/{subjectId}/materials
GET    /users/{userId}/subjects/{subjectId}/materials
GET    /users/{userId}/subjects/{subjectId}/materials/{materialId}
DELETE /users/{userId}/subjects/{subjectId}/materials/{materialId}
```

---

## Resumos

```http
POST /materials/{materialId}/summaries
GET  /materials/{materialId}/summaries
```

---

## RAG

```http
POST /materials/{materialId}/ask
```

Exemplo:

```json
{
  "question": "Quais tecnologias foram utilizadas neste projeto?"
}
```

---

# ✅ Testes

Atualmente o projeto possui cobertura de:

- Services
- Controllers
- DTOs
- Entities
- PDFBox
- File Storage
- Ollama Integration

Mais de 100 testes automatizados garantindo estabilidade da aplicação.

---

# 🚀 Como Executar

## Clonar o projeto

```bash
git clone https://github.com/seu-usuario/studyflow-ai.git
```

## Instalar dependências

```bash
mvn clean install
```

## Subir PostgreSQL

Configure:

```properties
spring.datasource.url=
spring.datasource.username=
spring.datasource.password=
```

---

## Iniciar Ollama

Instalar modelos:

```bash
ollama pull llama3.1:8b
ollama pull nomic-embed-text
```

Executar:

```bash
ollama serve
```

---

## Executar aplicação

```bash
mvn spring-boot:run
```

---

# 📖 Swagger

Após subir a aplicação:

```text
http://localhost:8080/swagger-ui/index.html
```

---

# 🎯 Roadmap

## Concluído

- [x] CRUD de Usuários
- [x] CRUD de Subjects
- [x] Upload de PDFs
- [x] PDFBox
- [x] Geração de Resumos
- [x] Chat
- [x] Embeddings
- [x] Busca Semântica
- [x] RAG Vetorial

## Próximas Funcionalidades

- [ ] Flashcards gerados por IA
- [ ] Quiz automático
- [ ] PGVector
- [ ] OpenTelemetry
- [ ] Grafana
- [ ] Agente de Estudos
- [ ] Planejamento Inteligente de Estudos

---

# 👨‍💻 Autor

**Cauã Dantas Barbosa**

Estagiário de Desenvolvimento na SEFAZ-SE e estudante de Ciência da Computação pela UNIT.

Foco em:

- Java
- Spring Boot
- IA Generativa
- RAG
- Ollama
- Observabilidade
- Arquitetura de Software

---
