# build the Java code into a jar
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
# gradlew can get Windows line endings (CRLF), which Linux can't run, so we remove them just in case
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
RUN ./gradlew jar --no-daemon && cp build/libs/*.jar /app.jar
 
# build image
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app.jar ./app.jar
COPY web ./web
EXPOSE 8080
CMD ["java", "-cp", "app.jar", "PuzzleDoor.Web.WebServer"]
 