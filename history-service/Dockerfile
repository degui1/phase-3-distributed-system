FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY grpc-contracts/pom.xml grpc-contracts/
COPY appointment-service/pom.xml appointment-service/
COPY history-service/pom.xml history-service/
COPY notification-service/pom.xml notification-service/
COPY grpc-contracts/src grpc-contracts/src
COPY history-service/src history-service/src
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -pl history-service -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/history-service/target/history-service.jar app.jar
USER 10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
