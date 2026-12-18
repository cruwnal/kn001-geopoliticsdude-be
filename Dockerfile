# Red Hat UBI images from the anonymous-pull host, so CI/Render builds need no registry credentials.
# ---- build stage -------------------------------------------------------------
FROM registry.access.redhat.com/ubi9/openjdk-25:latest AS build

# Copy build files first so the dependency layer is cached until the pom changes.
COPY --chown=185:0 .mvn/ /home/default/build/.mvn/
COPY --chown=185:0 mvnw pom.xml /home/default/build/
WORKDIR /home/default/build
RUN sh mvnw -q -B dependency:go-offline

COPY --chown=185:0 src/ src/
# Tests run in CI, not in the image build.
RUN sh mvnw -q -B -DskipTests package

# ---- runtime stage -----------------------------------------------------------
FROM registry.access.redhat.com/ubi9/openjdk-25-runtime:latest

COPY --from=build --chown=185:0 /home/default/build/target/*.jar /deployments/app.jar

# Non-root user provided by the Red Hat OpenJDK images.
USER 185
EXPOSE 8080

# Bind address (SERVER_ADDRESS), DB and Redis settings are supplied at runtime; none are baked in.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/deployments/app.jar"]
