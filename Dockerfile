# ---------- Stage 0: healthcheck binery import ----------
# Import healthcheck image
FROM ghcr.io/tarampampam/microcheck:1.4.0@sha256:c9f79cd408626de7c10f2d487d67339f49adf0ba61dde96ede65343269db1f85 AS healthcheck

# ---------- Stage 1: build the code and a small Java runtime ----------
FROM eclipse-temurin:21-jdk@sha256:c861c938f5ca89b5f2c22ac53d1dc270a1b029bace4fbccb6aa7966d569656d0 AS build

WORKDIR /src
COPY . .

# gradlew can get Windows line endings (CRLF), which Linux can't run
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

# your code and its libraries (like PDFBox) as jars in /dist/lib
RUN ./gradlew installDist --no-daemon && mv build/install/* /dist
# a Java runtime with only the modules the jars use, plus jdk.random (RNG's algorithm, which jdeps can't see)
RUN jlink --add-modules "$(jdeps --ignore-missing-deps -q --multi-release 21 --print-module-deps --class-path '/dist/lib/*' /dist/lib/*.jar),jdk.random,jdk.unsupported" \
          --strip-debug --no-man-pages --no-header-files --compress=zip-6 --output /javaruntime

# ---------- Stage 2: the image that actually runs ----------
FROM debian:trixie-slim@sha256:8aa5a7bf5a1955bddbe7d74fcdd0b91ab30e74362a8b73af672b0481b35b44a0
COPY --from=healthcheck /bin/httpcheck /bin/httpcheck

# fonts for the "Level N" text on the handouts
# skip apt prompts (use defaults aka)
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig && rm -rf /var/lib/apt/lists/*

COPY --from=build /javaruntime /opt/java
ENV PATH="/opt/java/bin:$PATH"

WORKDIR /app
COPY --from=build /dist/lib ./lib
COPY web ./web
COPY assets ./assets

EXPOSE 8080

# healthcheck for server setup
HEALTHCHECK --interval=30s --timeout=10s --start-period=15s --retries=3 \
            CMD ["httpcheck", "http://127.0.0.1:8080/api/healthz"]

CMD ["java", "-Djava.awt.headless=true", "-cp", "lib/*", "PuzzleDoor.Web.WebServer"]
