# syntax=docker/dockerfile:1.7
# Dùng chung cho mọi service:  docker build --build-arg SERVICE=patient-service -t hospital-patient-service .
FROM eclipse-temurin:21-jdk AS build
ARG SERVICE
ARG APP_VERSION=1.0.0
WORKDIR /workspace
COPY . .
# sharing=locked: Compose build song song, nhiều Gradle cùng ghi một cache sẽ tranh khoá.
RUN --mount=type=cache,target=/root/.gradle,sharing=locked \
    test -n "${SERVICE}" \
    && sh ./gradlew ":${SERVICE}:bootJar" -PappVersion="${APP_VERSION}" --no-daemon \
    && java -Djarmode=tools -jar "${SERVICE}/build/libs/app.jar" extract --layers --destination /layers

FROM eclipse-temurin:21-jre-alpine
ARG APP_VERSION=1.0.0
RUN apk upgrade --no-cache && addgroup -S app && adduser -S -G app -u 10001 app
WORKDIR /app
# Layer ít thay đổi nằm trước để VPS chỉ kéo phần mã ứng dụng khi cập nhật.
COPY --from=build /layers/dependencies/ ./
COPY --from=build /layers/spring-boot-loader/ ./
COPY --from=build /layers/snapshot-dependencies/ ./
COPY --from=build /layers/application/ ./
ENV APP_VERSION=${APP_VERSION} \
    JDK_JAVA_OPTIONS="-XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -XX:MaxDirectMemorySize=32m -XX:+ExitOnOutOfMemoryError"
USER 10001
ENTRYPOINT ["java", "-jar", "app.jar"]
