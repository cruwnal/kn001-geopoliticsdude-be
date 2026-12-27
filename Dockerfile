FROM registry.access.redhat.com/ubi9/openjdk-25:latest AS build
COPY --chown=185:0 pom.xml /home/default/build/
WORKDIR /home/default/build
RUN mvn -q -B dependency:go-offline
COPY --chown=185:0 src/ src/
RUN mvn -q -B -DskipTests package

FROM registry.access.redhat.com/ubi9/openjdk-25-runtime:latest
COPY --from=build --chown=185:0 /home/default/build/target/*.jar /deployments/app.jar
USER 185
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/deployments/app.jar"]