FROM maven:3.9.9-eclipse-temurin-21@sha256:3a4ab3276a087bf276f79cae96b1af04f53731bec53fb2e651aca79e4b10211e AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src src
RUN mvn -B package -DskipTests
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN addgroup -S app && adduser -S app -G app && mkdir -p /app/storage/cvs && chown -R app:app /app
WORKDIR /app
COPY --from=build /workspace/target/*-1.0.0.jar app.jar
USER app
ENTRYPOINT ["java","-XX:MaxRAMPercentage=70","-jar","app.jar"]
