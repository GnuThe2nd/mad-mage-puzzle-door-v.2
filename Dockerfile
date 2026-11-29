# ---------- Stage 1: build the Java code ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
# gradlew can get Windows line endings (CRLF), which Linux can't run: remove them
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
# installDist puts your code AND the libraries it uses (like PDFBox) as jars in build/install/<project>/lib
RUN ./gradlew installDist --no-daemon && mv build/install/* /dist

# ---------- Stage 2: the small image that actually runs ----------
FROM eclipse-temurin:21-jre
# a font for the "Level N" text on the handouts
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /dist/lib ./lib
COPY web ./web
COPY assets ./assets
EXPOSE 8080
CMD ["java", "-cp", "lib/*", "PuzzleDoor.Web.WebServer"]