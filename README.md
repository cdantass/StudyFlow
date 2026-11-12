# 🚀 StudyFlow AI

Plataforma de estudo com IA local. Você envia PDFs, conversa com o conteúdo, gera resumos, faz quizzes que priorizam seus pontos fracos e revisa com flashcards. A IA roda localmente via [Ollama](https://ollama.com), então nenhum material sai da sua máquina.

O repositório tem duas partes:

```text
StudyFlow
├── AI/         Backend (Spring Boot)
└── frontend/   Frontend (React + TypeScript)
```

---

## ✨ Funcionalidades

- **Disciplinas e materiais:** organize PDFs por disciplina. O texto é extraído com PDFBox, dividido em chunks e indexado com embeddings.
- **Resumos:** resumo automático por material (textos longos são resumidos em partes).
- **Perguntas ao material (RAG):** respostas baseadas só nos trechos mais relevantes do PDF.
- **Chat por disciplina:** conversa com histórico, usando todos os materiais da disciplina como base.
- **Quiz adaptativo:** questões de múltipla escolha geradas a partir dos PDFs, com foco nos tópicos em que você mais erra.
- **Correção explicada:** ao errar, a IA explica a alternativa correta com base no material.
- **Questão parecida:** gera uma nova questão do mesmo assunto depois de um erro.
- **Flashcards:** pergunta e resposta gerados dos PDFs.
- **Desempenho:** acertos por tópico e perfil geral de estudo.

---

## 🛠️ Tecnologias

**Backend:** Java 21, Spring Boot 4.1.1, Spring Data JPA / Hibernate, PostgreSQL, Flyway, Apache PDFBox 3.0.5, springdoc-openapi (Swagger), Lombok, Maven.

**IA:** Ollama com `llama3.1:8b` (geração) e `nomic-embed-text` (embeddings).

**Frontend:** React 19, TypeScript, Vite, Tailwind CSS 4, React Router, Axios.

**Testes:** JUnit 5, Mockito, AssertJ (~150 testes).

---

## 📋 Pré-requisitos

- Java 21+
- PostgreSQL
- [Ollama](https://ollama.com)
- Node.js 20.19+ (ou 22.12+) para o frontend

---

## 🚀 Como executar

### 1. Clonar

```bash
git clone https://github.com/cdantass/StudyFlow.git
cd StudyFlow
```

### 2. Criar o banco

```sql
CREATE DATABASE studyflow;
```

As tabelas são criadas automaticamente pelo Flyway na primeira execução.

### 3. Baixar os modelos do Ollama

```bash
ollama pull llama3.1:8b
ollama pull nomic-embed-text
ollama serve
```

### 4. Configurar o backend

O `application.properties` não é versionado (contém credenciais). Crie `AI/src/main/resources/application.properties` a partir do exemplo e complete assim:

```properties
spring.config.import=optional:file:.env[.properties]
spring.application.name=AI

# Upload (sem isso o Spring limita a 1 MB)
spring.servlet.multipart.max-file-size=20MB
spring.servlet.multipart.max-request-size=20MB

# Banco
spring.datasource.url=jdbc:postgresql://localhost:5432/studyflow
spring.datasource.username=SEU_USUARIO
spring.datasource.password=SUA_SENHA

spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true

# Ollama
ollama.url=http://localhost:11434
ollama.model=llama3.1:8b
ollama.embedding-model=nomic-embed-text
ollama.num-ctx=8192
ollama.connect-timeout-seconds=5
ollama.read-timeout-seconds=300
```

Qualquer propriedade também pode ficar em um arquivo `.env` (formato `chave=valor`) na pasta de onde você roda a aplicação.

### 5. Rodar o backend

```bash
cd AI
./mvnw spring-boot:run     # ou: mvn spring-boot:run
```

- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui/index.html
- Os PDFs enviados ficam na pasta `uploads/`, relativa ao diretório de execução.

### 6. Rodar o frontend

```bash
cd frontend
npm install
npm run dev
```

Acesse http://localhost:5173. Em desenvolvimento, o Vite repassa `/api/*` para `http://localhost:8080`, então não é preciso configurar CORS. Para apontar para outra URL, defina `VITE_API_URL`.

---

## 📡 Endpoints

Erros seguem o formato `{ timestamp, status, error, message }`.

| Recurso | Método e rota | Descrição |
|---|---|---|
| Usuários | `POST /users` | Cria usuário |
| | `GET /users/{id}` | Busca usuário |
| | `DELETE /users/{id}` | Desativa usuário (soft delete) |
| Disciplinas | `POST`, `GET /users/{userId}/subjects` | Cria / lista |
| | `GET`, `PUT`, `DELETE /users/{userId}/subjects/{subjectId}` | Busca / renomeia / exclui |
| Materiais | `POST /users/{userId}/subjects/{subjectId}/materials` | Upload de PDF (multipart, campo `file`) |
| | `GET /users/{userId}/subjects/{subjectId}/materials` | Lista |
| | `GET`, `DELETE .../materials/{materialId}` | Busca / exclui |
| Resumos | `POST`, `GET /materials/{materialId}/summaries` | Gera / lista |
| RAG | `POST /materials/{materialId}/ask` | Pergunta sobre um material |
| Chat | `POST /chat/sessions` | Cria sessão para uma disciplina |
| | `POST /chat/{sessionId}/messages` | Envia mensagem |
| Quiz | `POST /subjects/{subjectId}/adaptive-quiz` | Gera quiz adaptativo |
| | `GET /quiz/sessions/{sessionId}` | Busca sessão e questões |
| | `POST /quiz/questions/{questionId}/answer` | Responde (A, B, C ou D) |
| | `GET /quiz/sessions/{sessionId}/result` | Resultado da sessão |
| | `POST /quiz/follow-up/{questionId}` | Gera questão parecida |
| Flashcards | `POST`, `GET /subjects/{subjectId}/flashcards` | Gera / lista |
| Analytics | `GET /subjects/{subjectId}/analytics` | Desempenho por tópico |
| | `GET .../analytics/strengths` · `.../weaknesses` | Tópicos ≥ 80% · < 60% |
| Perfil | `GET /users/{userId}/study-profile/{subjectId}` | Perfil de estudo |
| Tutor | `POST /tutor` | Roteador de intenção simples |

---

## 🔄 Como funciona

**Upload:** PDF → texto (PDFBox) → chunks de ~1000 caracteres com sobreposição → embedding de cada chunk (Ollama) → salvo no banco. O upload só responde depois de indexar tudo, então PDFs grandes podem demorar.

**RAG:** pergunta → embedding → similaridade de cosseno com os chunks → 5 trechos mais relevantes → prompt para o Llama 3.1 → resposta.

**Quiz adaptativo:** o desempenho por tópico define o foco do prompt; a IA devolve JSON, que é validado antes de salvar. Ao errar, a IA explica a alternativa correta usando os trechos mais relacionados à questão.

---

## 🗄️ Modelo de dados

```text
User
 └── Subject
      ├── StudyMaterial ── MaterialChunk (texto + embedding)
      │        └── Summary
      ├── Flashcard
      ├── ChatSession ── ChatMessage
      └── QuizSession ── QuizQuestion ── QuizAttempt
User ── StudyProfile
```

Os embeddings ficam como texto na coluna `material_chunks.embedding`, e a similaridade é calculada em memória.

---

## 🧪 Testes

```bash
cd AI
./mvnw test
```

São ~150 testes cobrindo services, controllers, DTOs, entidades, PDFBox, armazenamento de arquivos, parsing de JSON da IA e Ollama. O teste de contexto completo (`AiApplicationTests`) fica desabilitado porque exige PostgreSQL.

---

## ⚠️ Limitações conhecidas

- **Sem autenticação.** Não há login nem tokens: o `userId` vai na URL e o frontend entra pelo ID do usuário. Não exponha a API na internet.
- PDFs escaneados (só imagem) não são suportados; não há OCR.
- Upload, resumos e quizzes são síncronos e podem levar minutos, dependendo do modelo e do hardware.
- A busca semântica carrega os chunks em memória; não escala para bibliotecas muito grandes.
- Não há endpoint para listar o histórico do chat; o frontend guarda a conversa no navegador.

---

## 🎯 Roadmap

**Concluído**

- [x] CRUD de usuários e disciplinas
- [x] Upload de PDFs, extração, chunks e embeddings
- [x] Resumos, RAG e busca semântica
- [x] Chat por disciplina
- [x] Quiz adaptativo com correção explicada e questão parecida
- [x] Flashcards
- [x] Analytics e perfil de estudo
- [x] Frontend React + TypeScript

**Próximos passos**

- [ ] Autenticação JWT e autorização por dono
- [ ] pgvector para a busca semântica
- [ ] Processamento assíncrono de upload e geração
- [ ] Streaming (SSE) no chat e endpoint de histórico
- [ ] Revisão espaçada de flashcards
- [ ] Docker Compose (Postgres + app)
- [ ] Planejamento inteligente de estudos
- [ ] OpenTelemetry e Grafana