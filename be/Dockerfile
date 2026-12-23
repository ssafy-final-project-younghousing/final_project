# prod 배포용 이미지. 로컬 개발(dev)에서는 쓰지 않음 — ./gradlew bootRun 또는 IntelliJ로 직접 실행.
# com.uber:h3 네이티브 JNI(libc.so.6)는 musl 기반 Alpine이 아닌 glibc 기반 Noble 이미지가 필요하다.
FROM eclipse-temurin:21-jdk-noble AS build
WORKDIR /workspace

COPY build.gradle settings.gradle ./
COPY gradle ./gradle
COPY gradlew ./
RUN chmod +x gradlew
RUN ./gradlew dependencies --no-daemon

COPY src ./src
RUN ./gradlew bootJar --no-daemon -x test

FROM eclipse-temurin:21-jre-noble
RUN groupadd -r housing && useradd -r -g housing housing
WORKDIR /app
USER housing
COPY --from=build /workspace/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
