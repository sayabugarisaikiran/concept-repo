# Campus Bookstore

[Run the React storefront](frontend/README.md) after starting the Java services.

A Java 21 lab with four standalone Maven projects. Choose from five DevOps books, add books to the cart, then place an order with a simulated payment. Prices are sample values. The cart is shared by users of this lab instance and resets when its process stops.

| Service | Port | Responsibility |
|---|---:|---|
| Products | 8080 | Serves the welcome page and the five-book catalog and cover images |
| Cart | 8081 | Holds the selected books and quantities in memory |
| Orders | 8082 | Checks the cart, looks up each price, requests a demo payment, and clears the cart |
| Payment | 8083 | Approves a positive demo amount without handling real payment information |

## Build

Use JDK 21 and Maven 3.9. From this directory, build each service from its own POM:

```sh
(
  set -e
  for service in products cart orders payment; do
    mvn -f "$service/pom.xml" clean package
  done
)
```

## Run

Open four terminals in this directory and run one command per terminal:

```sh
java -jar products/target/products-1.0.0.jar
java -jar cart/target/cart-1.0.0.jar
java -jar orders/target/orders-1.0.0.jar
java -jar payment/target/payment-1.0.0.jar
```

Open port 8080 in the browser. In iximiuz Labs, forward port 8080. Run all four processes on the same machine. Products communicates with Cart and Orders over loopback, so the browser only needs access to Products.

## Classroom demo

1. Add any book and stop Payment in its terminal with Ctrl+C.
2. Select **Proceed to payment**. The page reports that Payment is unavailable and keeps the book in the cart.
3. Start Payment again and select **Proceed to payment**. The confirmation screen opens, then takes you to Orders.

Each service returns `UP` on `GET /health`. The checkout also tests that the services can complete a transaction together.
