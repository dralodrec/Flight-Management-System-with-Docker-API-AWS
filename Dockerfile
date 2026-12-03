ARG JAVA_IMAGE=eclipse-temurin:27-jdk

# Stage 1: Build application
FROM ${JAVA_IMAGE} AS build

WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./

RUN chmod +x mvnw
RUN ./mvnw dependency:go-offline -B

COPY src src

RUN ./mvnw clean package -DskipTests -B

# Stage 2: Run application
FROM ${JAVA_IMAGE}

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]