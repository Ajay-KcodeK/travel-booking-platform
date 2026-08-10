# syntax=docker/dockerfile:1.7

FROM maven:3.9.16-eclipse-temurin-21-noble AS build

WORKDIR /workspace

COPY pom.xml ./
COPY .mvn/ .mvn/

RUN --mount=type=secret,id=corporate_ca,required=false \
    if [ -f /run/secrets/corporate_ca ]; then \
        keytool -importcert -noprompt -cacerts -storepass changeit \
            -alias local-build-network-root \
            -file /run/secrets/corporate_ca; \
    fi

RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress dependency:go-offline

COPY src/ src/

ARG JAR_FILE=target/*.jar

RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress package -DskipTests \
    && cp ${JAR_FILE} application.jar \
    && java -Djarmode=tools \
        -jar application.jar \
        extract --layers --destination /workspace/extracted

FROM eclipse-temurin:21-jre-noble AS runtime

RUN apt-get update \
    && apt-get install --no-install-recommends --yes curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 travel \
    && useradd --uid 10001 --gid 10001 --no-create-home \
        --home-dir /application --shell /usr/sbin/nologin travel

WORKDIR /application

COPY --from=build --chown=10001:10001 /workspace/extracted/dependencies/ ./
COPY --from=build --chown=10001:10001 /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=10001:10001 /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=10001:10001 /workspace/extracted/application/ ./

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

USER 10001:10001

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=6 \
    CMD curl --fail --silent --show-error --max-time 2 http://localhost:8080/readyz || exit 1

ENTRYPOINT ["java", "-jar", "application.jar"]
