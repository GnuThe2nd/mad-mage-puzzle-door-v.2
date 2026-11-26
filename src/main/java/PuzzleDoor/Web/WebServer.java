package PuzzleDoor.Web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.SimpleFileServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * The web server, using the HTTP server that comes with Java.
 * <ul>
 *   <li>Every file in the {@code web} folder (next to {@code assets}) is sent as it is:
 *       {@code web/dm/index.html} is {@code /dm/}, {@code web/dm/dm.js} is {@code /dm/dm.js}.
 *       Edit those files anywhere; a browser refresh shows the change.</li>
 *   <li>Addresses under {@code /api} are answered by Java. The JavaScript calls them with fetch.</li>
 * </ul>
 */
public final class WebServer {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // The frontend
        server.createContext("/", SimpleFileServer.createFileHandler(Path.of("web").toAbsolutePath()));

        // The backend
        server.createContext("/api/seed", WebServer::handleSeed);

        server.start();
        System.out.println("http://localhost:" + PORT + "/dm/");
    }

    /** /api/seed?seed=...&format=... : prints the seed and the format, and answers with a line of text. */
    private static void handleSeed(HttpExchange exchange) throws IOException {
        Map<String, String> params = queryParams(exchange); // e.g. {seed=HalasterBlackcloak, format=pdf}
        String seed = params.getOrDefault("seed", "");
        String format = params.getOrDefault("format", "");
        System.out.println("Got seed: " + seed + ", format: " + format);

        byte[] body = ("Java got the seed " + seed + " and the format " + format).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(200, body.length); // 200 = OK
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    /** Reads "?seed=abc&format=pdf" from the address into {seed=abc, format=pdf}. */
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