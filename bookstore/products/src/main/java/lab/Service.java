package lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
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

    private static final int PRICE_CENTS = 1200;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static void forward(HttpExchange exchange, String url)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(6))
                .method(exchange.getRequestMethod(), HttpRequest.BodyPublishers.noBody())
                .build();
        try {
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            reply(exchange, response.statusCode(), "text/plain", response.body());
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

            case "GET /" -> {
                try (var page = Service.class.getResourceAsStream("/index.html")) {
                    if (page == null) throw new IOException("Missing welcome page");
                    reply(exchange, 200, "text/html", new String(page.readAllBytes(), UTF_8));
                }
            }
            case "GET /products" -> reply(exchange, 200, "application/json",
                    "{\"title\":\"The Little Book of Builds\",\"priceCents\":" + PRICE_CENTS + "}");
            case "GET /price" -> reply(exchange, 200, "text/plain", Integer.toString(PRICE_CENTS));
            case "GET /cart", "PUT /cart", "DELETE /cart" ->
                    forward(exchange, "http://127.0.0.1:8081/cart");
            case "POST /orders" -> forward(exchange, "http://127.0.0.1:8082/orders");
            default -> reply(exchange, 404, "text/plain", "Route not found");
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
