# ---------- Stage 1: build the code and a small Java runtime ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
# gradlew can get Windows line endings (CRLF), which Linux can't run
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
# your code and its libraries (like PDFBox) as jars in /dist/lib
RUN ./gradlew installDist --no-daemon && mv build/install/* /dist
# a Java runtime with only the modules the jars use, plus jdk.random (RNG's algorithm, which jdeps can't see)
RUN jlink --add-modules "$(jdeps --ignore-missing-deps -q --multi-release 21 --print-module-deps --class-path '/dist/lib/*' /dist/lib/*.jar),jdk.random" \
          --strip-debug --no-man-pages --no-header-files --compress=zip-6 --output /javaruntime

# ---------- Stage 2: the image that actually runs ----------
FROM debian:stable-slim
# fonts for the "Level N" text on the handouts
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig && rm -rf /var/lib/apt/lists/*
COPY --from=build /javaruntime /opt/java
ENV PATH="/opt/java/bin:$PATH"
WORKDIR /app
COPY --from=build /dist/lib ./lib
COPY web ./web
COPY assets ./assets
EXPOSE 8080
CMD ["java", "-Djava.awt.headless=true", "-cp", "lib/*", "PuzzleDoor.Web.WebServer"]