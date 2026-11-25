# Packages the jar built by `./mvnw verify` with the content and contracts the expedition authority loads (#90).
# Build context: the repository root (see server/compose.staging.yml and /.dockerignore). No secrets are baked in.
FROM eclipse-temurin:25-jre@sha256:4ed132f6832e9804b123e89a849a7b4502756ae64a4ee08ebab939d9d5d0a9fa
WORKDIR /app
COPY server/service/target/luna-dust-service.jar app.jar
COPY content content
COPY contracts contracts
ENV LUNA_CONTENT_ROOT=/app
USER 65532:65532
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
