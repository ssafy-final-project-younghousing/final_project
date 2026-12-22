# prod 배포용 이미지. 로컬 개발(dev)에서는 쓰지 않음 — ./gradlew bootRun 또는 IntelliJ로 직접 실행.
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY build.gradle settings.gradle ./
COPY gradle ./gradle
COPY gradlew ./
RUN chmod +x gradlew
RUN ./gradlew dependencies --no-daemon

COPY src ./src
RUN ./gradlew bootJar --no-daemon -x test

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S housing && adduser -S housing -G housing
WORKDIR /app
USER housing
COPY --from=build /workspace/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
