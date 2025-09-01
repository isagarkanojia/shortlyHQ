# Use Maven + JDK 17 to build the app
FROM maven:3.9.2-eclipse-temurin-17 AS build

# Set working directory
WORKDIR /app

# Copy pom.xml and download dependencies (cached layer)
COPY pom.xml .
RUN mvn dependency:go-offline

# Copy source code and build JAR
COPY src ./src
RUN mvn clean package -DskipTests

# Use OpenJDK 17 runtime for the app
FROM openjdk:17-jdk-slim

# Set working directory inside container
WORKDIR /app

# Copy built jar from build stage
COPY --from=build /app/target/short.ly-0.0.1-SNAPSHOT.jar app.jar

# Expose port
EXPOSE 2000

# Run Spring Boot, binding to 0.0.0.0
CMD ["java", "-Dserver.address=0.0.0.0", "-jar", "app.jar"]
