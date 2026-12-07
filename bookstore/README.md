# Campus Bookstore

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

## Show Maven tests in class

Open **Maven lab** in the bookstore menu, or open `/maven` on port 8080. Keep Products running while you build in another terminal from this directory. The dashboard reads local Maven XML reports every four seconds and shows test names, results, durations, and assertion messages. It reads the files Maven writes, so a new result appears after its report is written. If Products runs from a different working directory, pass `-Dbookstore.reportsRoot=/absolute/path/to/bookstore` before `-jar`.

### Unit tests with package

```sh
mvn -f cart/pom.xml clean package
mvn -f payment/pom.xml clean package
```

Watch for `surefire:test` and `Tests run:` in Maven's output. `package` includes the earlier `test` phase, so the unit tests must pass before the JAR is packaged. Use `mvn -f cart/pom.xml test` to stop after testing. Surefire reports are under `cart/target/surefire-reports/` and `payment/target/surefire-reports/`.

### Live integration tests with verify

Use a dedicated lab instance, start all four services, and leave the cart empty. The test adds two books and performs a checkout against the running app. It cleans up its cart items when checkout fails. This run is separate from any browser tab's order history.

```sh
mvn -f orders/pom.xml -Plive-tests verify
```

1. Run the command and watch the catalog/cart and two-book checkout tests pass.
2. Stop only Payment and rerun the same command. The catalog/cart check still passes. The checkout fails with HTTP 503, and Maven reports `BUILD FAILURE`.
3. Restart Payment and rerun the command. Both integration tests pass again.

The `live-tests` profile binds Failsafe to `integration-test` and `verify`. Its reports are under `orders/target/failsafe-reports/`. `package` stops before those phases. The dashboard displays the reports still on disk, so an older integration result can remain visible after a later `package` without `clean`.
