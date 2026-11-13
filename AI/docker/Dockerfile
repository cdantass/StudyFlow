# ---------- build ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Camada separada das dependências: só refaz se o pom.xml mudar
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src
# maven.test.skip também NÃO compila os testes (-DskipTests ainda compila).
# Rode os testes no CI ou localmente com ./mvnw test.
RUN mvn -q -B package -Dmaven.test.skip=true

# ---------- runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Usuário sem privilégios; /app/uploads é onde o FileStorageService grava os PDFs
RUN groupadd --system app && useradd --system --gid app --home /app app \
    && mkdir -p /app/uploads && chown -R app:app /app

COPY --from=build --chown=app:app /build/target/*.jar /app/app.jar

USER app
EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]