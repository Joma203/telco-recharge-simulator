# ---- Stage 1: build the jar ----
FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q clean package -DskipTests

# ---- Stage 2: runtime ----
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN useradd --system --create-home --uid 10001 telco \
    && mkdir -p /app/data \
    && chown -R telco:telco /app

COPY --from=build /workspace/target/telco-recharge-simulator-*.jar /app/app.jar

ENV TELCO_DATABASE_PATH=/app/data/telco.db \
    SERVER_PORT=8080 \
    JAVA_OPTS=""

VOLUME ["/app/data"]
EXPOSE 8080

USER telco

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
