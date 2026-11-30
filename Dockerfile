FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/medicalclinic-0.0.1-SNAPSHOT.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]