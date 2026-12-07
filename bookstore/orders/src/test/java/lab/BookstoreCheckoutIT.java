package lab;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookstoreCheckoutIT {
    private static final String BASE = "http://127.0.0.1:8080";
    private static final String PHOENIX = "phoenix-project";
    private static final String UNICORN = "unicorn-project";

    @Test
    void productsServesTheCatalogAndProxiesTheCart() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            String catalog = checked(client, "GET", "/products", "", 200);
            assertTrue(catalog.contains("The Phoenix Project"));
            checked(client, "GET", "/cart", "", 200);
        }
    }

    @Test
    void twoBookCheckoutConfirmsPaymentAndClearsTheCart() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            assertEquals("", checked(client, "GET", "/cart", "", 200),
                    "Start with an empty cart in a dedicated lab instance.");
            List<String> added = new ArrayList<>();
            try {
                checked(client, "POST", "/cart", PHOENIX, 200);
                added.add(PHOENIX);
                checked(client, "POST", "/cart", UNICORN, 200);
                added.add(UNICORN);
                String receipt = checked(client, "POST", "/orders", "", 201);
                assertTrue(receipt.contains("\"bookId\":\"" + PHOENIX + "\""), receipt);
                assertTrue(receipt.contains("\"bookId\":\"" + UNICORN + "\""), receipt);
                assertTrue(receipt.contains("\"totalCents\":2600,"), receipt);
                assertEquals("", checked(client, "GET", "/cart", "", 200));
                added.clear();
            } finally {
                for (String id : added) {
                    checked(client, "DELETE", "/cart", id, 200);
                }
            }
        }
    }

    private String checked(HttpClient client, String method, String path, String body, int status)
            throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + path))
                .timeout(Duration.ofSeconds(12))
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body();
    }
}
