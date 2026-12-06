package lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Service {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8081), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", Service::handle);
        server.start();
        System.out.println("Cart Service is listening on port 8081");
    }

    private static final AtomicReference<String> IN_CART = new AtomicReference<>("");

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

            case "GET /cart" -> reply(exchange, 200, "text/plain", IN_CART.get());
            case "PUT /cart" -> {
                String id = new String(exchange.getRequestBody().readNBytes(64), UTF_8);
                if (!id.matches("[a-z-]{1,63}")) {
                    reply(exchange, 400, "text/plain", "Expected a book ID.");
                    return;
                }
                IN_CART.set(id);
                reply(exchange, 200, "text/plain", id);
            }
            case "DELETE /cart" -> {
                String ordered = new String(exchange.getRequestBody().readNBytes(64), UTF_8);
                if (ordered.isEmpty()) {
                    IN_CART.set("");
                } else {
                    IN_CART.updateAndGet(current -> current.equals(ordered) ? "" : current);
                }
                reply(exchange, 200, "text/plain", IN_CART.get());
            }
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
