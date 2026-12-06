import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", Main::showLandingPage);
        server.start();
        System.out.println("Java Standalone is running on port " + server.getAddress().getPort());
    }

    private static void showLandingPage(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!exchange.getRequestURI().getPath().equals("/")) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            if (!exchange.getRequestMethod().equals("GET")) {
                exchange.getResponseHeaders().set("Allow", "GET");
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            byte[] page = """
                    <!doctype html>
                    <html lang="en">
                    <meta charset="utf-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>Java Standalone</title>
                    <style>
                      body { max-width: 42rem; margin: 3rem auto; padding: 0 1.25rem;
                             color: #17283c; background: #f1f5fa; font: 1.05rem/1.6 system-ui; }
                      h1 { line-height: 1.15; }
                      code { color: #17477a; overflow-wrap: anywhere; }
                    </style>
                    <main>
                      <h1>Java Standalone is running</h1>
                      <p><code>Main.java → Main.class → java-standalone.jar</code></p>
                    </main>
                    </html>
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, page.length);
            exchange.getResponseBody().write(page);
        }
    }
}
