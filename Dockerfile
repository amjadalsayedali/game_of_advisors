FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /workspace

COPY gradlew ./
COPY gradle/wrapper/ gradle/wrapper/
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew --version

COPY settings.gradle build.gradle ./
RUN --mount=type=cache,target=/root/.gradle/caches \
    ./gradlew --no-daemon help

COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.gradle/caches \
    ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre-noble
WORKDIR /app
COPY --from=build /workspace/build/libs/*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
