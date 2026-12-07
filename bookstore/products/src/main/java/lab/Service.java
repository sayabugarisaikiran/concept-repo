package lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Service {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", Service::handle);
        server.start();
        System.out.println("Products Service is listening on port 8080");
    }

    private record Book(String id, String title, String author, int priceCents) {
        String json() {
            return """
                    {"id":"%s","title":"%s","author":"%s","priceCents":%d}
                    """.formatted(id, title, author, priceCents).strip();
        }
    }

    private static final Book[] CATALOG = {
        new Book("phoenix-project", "The Phoenix Project", "Gene Kim, Kevin Behr, and George Spafford", 1200),
        new Book("unicorn-project", "The Unicorn Project", "Gene Kim", 1400),
        new Book("devops-handbook", "The DevOps Handbook (Second Edition)", "Gene Kim, Jez Humble, Patrick Debois, and John Willis", 1800),
        new Book("devops-for-dummies", "DevOps For Dummies", "Emily Freeman", 1100),
        new Book("real-world-devops", "Real-World DevOps Practices", "B. Thangaraju", 1600)
    };

    private static Book findBook(String id) {
        return Arrays.stream(CATALOG).filter(book -> book.id().equals(id)).findFirst().orElse(null);
    }
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static void forward(HttpExchange exchange, String url, String body)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(9))
                .method(exchange.getRequestMethod(), HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            String contentType = response.headers().firstValue("Content-Type").orElse("text/plain");
            reply(exchange, response.statusCode(), contentType.split(";", 2)[0], response.body());
        } catch (IOException error) {
            String service = url.endsWith("/cart") ? "Cart" : "Orders";
            reply(exchange, 503, "text/plain", service + " Service is unavailable. Start it and retry.");
        }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                route(exchange);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                reply(exchange, 503, "text/plain", "Request interrupted. Try again.");
            }
        }
    }

    private static void route(HttpExchange exchange) throws IOException, InterruptedException {
        switch (exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()) {
            case "GET /health" -> reply(exchange, 200, "text/plain", "UP");

            case "GET /" -> servePage(exchange, "/index.html");
            case "GET /maven" -> servePage(exchange, "/maven.html");
            case "GET /maven/reports" -> reply(exchange, 200, "application/json", MavenReports.read());
            case "GET /products" -> reply(exchange, 200, "application/json",
                    Arrays.stream(CATALOG).map(Book::json).collect(Collectors.joining(",", "[", "]")));
            case "GET /price" -> {
                Book book = findBook(exchange.getRequestURI().getQuery());
                if (book == null) reply(exchange, 404, "text/plain", "Book not found");
                else reply(exchange, 200, "text/plain", Integer.toString(book.priceCents()));
            }
            case "POST /cart", "PATCH /cart", "DELETE /cart" -> {
                String id = new String(exchange.getRequestBody().readNBytes(64), UTF_8);
                if (findBook(id) == null) reply(exchange, 404, "text/plain", "Book not found");
                else forward(exchange, "http://127.0.0.1:8081/cart", id);
            }
            case "GET /cart" -> forward(exchange, "http://127.0.0.1:8081/cart", "");
            case "POST /orders" -> forward(exchange, "http://127.0.0.1:8082/orders", "");
            default -> {
                String path = exchange.getRequestURI().getPath();
                if ("GET".equals(exchange.getRequestMethod()) && path.matches("/covers/[a-z-]+[.]png")) {
                    try (var cover = Service.class.getResourceAsStream(path)) {
                        if (cover != null) {
                            byte[] bytes = cover.readAllBytes();
                            exchange.getResponseHeaders().set("Content-Type", "image/png");
                            exchange.sendResponseHeaders(200, bytes.length);
                            exchange.getResponseBody().write(bytes);
                            return;
                        }
                    }
                }
                reply(exchange, 404, "text/plain", "Route not found");
            }
        }
    }

    private static void servePage(HttpExchange exchange, String resource) throws IOException {
        try (var page = Service.class.getResourceAsStream(resource)) {
            if (page == null) throw new IOException("Missing page: " + resource);
            reply(exchange, 200, "text/html", new String(page.readAllBytes(), UTF_8));
        }
    }

    private static void reply(HttpExchange exchange, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
