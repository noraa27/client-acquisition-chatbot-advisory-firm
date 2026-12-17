# 1) Build the .jar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# 2) Final image: just Java and the .jar
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd -r -u 1001 app
COPY --from=build /app/target/gestoria-chatbot-*.jar app.jar
USER app
EXPOSE 8080
# Keep memory low so it fits comfortably on a small server
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Duser.timezone=Europe/Madrid"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
