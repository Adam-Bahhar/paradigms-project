FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress package

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl && apt-get clean && groupadd --system recruitment && useradd --system --gid recruitment recruitment
WORKDIR /app
COPY --from=build /build/target/recruitment-0.1.0.jar /app/recruitment.jar
RUN mkdir -p /app/storage/cvs && chown -R recruitment:recruitment /app
USER recruitment
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/recruitment.jar"]
