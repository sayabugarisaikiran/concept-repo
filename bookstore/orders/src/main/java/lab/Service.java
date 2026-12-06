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
import java.time.Instant;
import java.util.StringJoiner;
import java.util.UUID;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Service {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8082), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", Service::handle);
        server.start();
        System.out.println("Orders Service is listening on port 8082");
    }

    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static synchronized void placeOrder(HttpExchange exchange)
            throws IOException, InterruptedException {
        var items = new StringJoiner(",", "[", "]");
        int total = 0;
        try {
            String cart = call("GET", 8081, "/cart", "");
            if (cart.isEmpty()) {
                reply(exchange, 409, "text/plain", "Add a book to your cart first.");
                return;
            }
            for (String line : cart.split("\n")) {
                String[] parts = line.split("=", 2);
                String id = parts[0];
                int quantity = Integer.parseInt(parts[1]);
                int price = Integer.parseInt(call("GET", 8080, "/price?" + id, ""));
                total += price * quantity;
                items.add("""
                        {"bookId":"%s","quantity":%d,"unitCents":%d}
                        """.formatted(id, quantity, price).strip());
            }
            call("POST", 8083, "/payments", Integer.toString(total));
            call("POST", 8081, "/checkout", cart);
        } catch (IOException error) {
            reply(exchange, 503, "text/plain", error.getMessage());
            return;
        }
        String receipt = """
                {"orderNumber":"%s","items":%s,"totalCents":%d,"placedAt":"%s"}
                """.formatted(UUID.randomUUID(), items, total, Instant.now());
        reply(exchange, 201, "application/json", receipt);
    }

    private static String call(String method, int port, String path, String body)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(1))
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        String service = switch (port) {
            case 8080 -> "Products";
            case 8081 -> "Cart";
            default -> "Payment";
        };
        HttpResponse<String> response;
        try {
            response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException error) {
            throw new IOException(service + " Service is unavailable. Start it and retry.", error);
        }
        if (response.statusCode() == 409 && port == 8081) {
            throw new IOException(response.body().strip());
        }
        if (response.statusCode() != 200) throw new IOException(service + " Service rejected the request.");
        return response.body().strip();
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

            case "POST /orders" -> placeOrder(exchange);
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
