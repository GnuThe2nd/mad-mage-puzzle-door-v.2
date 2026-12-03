package PuzzleDoor.Web;

import PuzzleDoor.FileTools.FileCompactor;
import PuzzleDoor.FileTools.ImageGenerator;
import PuzzleDoor.Passcode.PasscodeGenerator;
import PuzzleDoor.Passcode.PasscodeSet;
import PuzzleDoor.Runes.RDSGenerator;
import PuzzleDoor.Runes.RuneDialSet;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.SimpleFileServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class WebServer {

    private static final String DOMAIN = "http://localhost:";
    private static final int PORT = 8080;
    private static final String SUBDOMAIN_DM = "/dm";
    private static final String SUBDOMAIN_PUZZLEDOOR = "/puzzledoor/#";

    public static void main(String[] args) throws IOException {
        FileCompactor fileCompactor = new FileCompactor(new ImageGenerator(Path.of("assets")));

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", SimpleFileServer.createFileHandler(Path.of("web").toAbsolutePath()));
        server.createContext("/api/file", exchange -> handleFile(exchange, fileCompactor));
        server.createContext("/api/healthz", WebServer::handleHealth);
        server.createContext("/assets/runes", SimpleFileServer.createFileHandler(Path.of("assets/runes").toAbsolutePath()));
        server.start();
        System.out.println(DOMAIN + PORT + SUBDOMAIN_DM);
    }

    // /health -> 200 "OK"
    private static void handleHealth(HttpExchange exchange) throws IOException {
        if ("HEAD".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
            return;
        }
        send(exchange, 200, "text/plain; charset=utf-8", "OK".getBytes(StandardCharsets.UTF_8));
    }

    // /api/file?seed=...&format=pdf or zip
    private static void handleFile(HttpExchange exchange, FileCompactor fileCompactor) throws IOException {
        Map<String, String> params = queryParams(exchange);
        try {
            String formatName = params.getOrDefault("format", "pdf").toUpperCase(Locale.ROOT);
            FileCompactor.Format format = FileCompactor.Format.valueOf(formatName);
            RuneDialSet dialSet = RDSGenerator.generate(params.get("seed"));
            PasscodeSet passcodeSet = PasscodeGenerator.generate(dialSet);
            String finalDoor = FinalDoorLink.fragment(dialSet);
            String origin = params.getOrDefault("origin", DOMAIN + PORT);
            System.out.println("Making " + format + " for seed " + dialSet.seed());

            ByteArrayOutputStream file = new ByteArrayOutputStream();
            fileCompactor.write(format, dialSet, passcodeSet, origin + SUBDOMAIN_PUZZLEDOOR + finalDoor, file);

            String fileName = "handouts " + dialSet.seed() + "." + formatName.toLowerCase(Locale.ROOT);
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            exchange.getResponseHeaders().set("X-Final-Door", finalDoor);
            String contentType = format == FileCompactor.Format.PDF ? "application/pdf" : "application/zip";
            send(exchange, 200, contentType, file.toByteArray());
        } catch (IllegalArgumentException e) {
            send(exchange, 400, "text/plain; charset=utf-8", String.valueOf(e.getMessage()).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            e.printStackTrace();
            send(exchange, 500, "text/plain; charset=utf-8", "Something went wrong, see the server console".getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    // "?seed=abc&format=pdf" -> {seed=abc, format=pdf}
    private static Map<String, String> queryParams(HttpExchange exchange) {
        Map<String, String> params = new HashMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) return params;
        for (String pair : query.split("&")) {
            String[] keyAndValue = pair.split("=", 2);
            if (keyAndValue.length == 2) {
                params.put(keyAndValue[0], URLDecoder.decode(keyAndValue[1], StandardCharsets.UTF_8));
            }
        }
        return params;
    }
}