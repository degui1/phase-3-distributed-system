FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY grpc-contracts/pom.xml grpc-contracts/
COPY appointment-service/pom.xml appointment-service/
COPY history-service/pom.xml history-service/
COPY notification-service/pom.xml notification-service/
COPY grpc-contracts/src grpc-contracts/src
COPY appointment-service/src appointment-service/src
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -pl appointment-service -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/appointment-service/target/appointment-service.jar app.jar
USER 10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
