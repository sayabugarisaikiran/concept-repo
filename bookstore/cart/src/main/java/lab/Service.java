package lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Service {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8081), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", Service::handle);
        server.start();
        System.out.println("Cart Service is listening on port 8081");
    }

    private static final Map<String, Integer> ITEMS = new LinkedHashMap<>();

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            route(exchange);
        }
    }

    private static String snapshot() {
        return ITEMS.entrySet().stream()
                .map(item -> item.getKey() + "=" + item.getValue())
                .collect(Collectors.joining("\n"));
    }

    private static synchronized void route(HttpExchange exchange) throws IOException {
        switch (exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()) {
            case "GET /health" -> reply(exchange, 200, "text/plain", "UP");
            case "GET /cart" -> reply(exchange, 200, "text/plain", snapshot());
            case "POST /cart", "PATCH /cart", "DELETE /cart" -> {
                String id = new String(exchange.getRequestBody().readNBytes(64), UTF_8);
                if (!id.matches("[a-z-]{1,63}")) {
                    reply(exchange, 400, "text/plain", "Expected a book ID.");
                    return;
                }
                String method = exchange.getRequestMethod();
                int quantity = ITEMS.getOrDefault(id, 0);
                if ("DELETE".equals(method) || ("PATCH".equals(method) && quantity <= 1)) {
                    ITEMS.remove(id);
                } else if ("PATCH".equals(method)) {
                    ITEMS.put(id, quantity - 1);
                } else {
                    if (quantity >= 99 || (quantity == 0 && ITEMS.size() >= 5)) {
                        reply(exchange, 409, "text/plain", "Cart limit reached.");
                        return;
                    }
                    ITEMS.put(id, quantity + 1);
                }
                reply(exchange, 200, "text/plain", snapshot());
            }
            case "POST /checkout" -> {
                String ordered = new String(exchange.getRequestBody().readNBytes(512), UTF_8);
                if (ordered.isEmpty() || !ordered.equals(snapshot())) {
                    reply(exchange, 409, "text/plain", "The cart changed during checkout. Review it and retry.");
                    return;
                }
                ITEMS.clear();
                reply(exchange, 200, "text/plain", "");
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
