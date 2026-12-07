# Campus Bookstore

A Java 21 lab with four standalone Maven projects. Browse five DevOps books, update the cart, and place an order. Prices are sample values and no funds are transferred. The lab shares one in-memory cart, which resets when the Cart service stops.

## Prerequisites

Use JDK 21 and Maven 3.9. From the repository root, run:

```sh
cd bookstore
java -version
mvn -version
```

Run the rest of the commands from the `bookstore` directory. Each service has its own `pom.xml`.

## Build all four JARs

```sh
(
  set -e
  for service in products cart orders payment; do
    mvn -f "$service/pom.xml" clean package
  done
)
```

Maven puts each JAR in its service's `target/` directory. The Cart and Payment unit tests run during these builds.

## Start the services

Open four terminals in the `bookstore` directory and run one command in each terminal. Leave the processes running.

| Service | Port | Command |
|---|---|---|
| Products | 8080 | `java -jar products/target/products-1.0.0.jar` |
| Cart | 8081 | `java -jar cart/target/cart-1.0.0.jar` |
| Orders | 8082 | `java -jar orders/target/orders-1.0.0.jar` |
| Payment | 8083 | `java -jar payment/target/payment-1.0.0.jar` |

Open `http://localhost:8080/`, or forward port **8080** in iximiuz Labs and open its URL. Run all four services on that same lab machine. Products serves the storefront, and the other services communicate over loopback.

## Show the unit tests

Open **Maven lab** from the bookstore menu, or open `/maven` on port 8080. Keep Products running. In a separate terminal in `bookstore`, run:

```sh
mvn -f cart/pom.xml test
mvn -f cart/pom.xml clean package
mvn -f payment/pom.xml clean package
```

Point out `surefire:test` and `Tests run:` in the terminal. The first command stops after the `test` phase. The two `package` commands run unit tests before creating their JARs. The dashboard shows **4 Cart tests** and **3 Payment tests**, read from `cart/target/surefire-reports/` and `payment/target/surefire-reports/`.

The dashboard checks for updated reports every four seconds. If Products is launched from another directory, supply the absolute path to the bookstore checkout with `-Dbookstore.reportsRoot=/absolute/path/to/bookstore` before `-jar`.

## Show a passing and failing integration test

Use a dedicated lab instance with an empty cart and all four services running. The test adds two books, checks out, and verifies the receipt and the empty cart. It cleans up its items if checkout fails.

1. Run both integration tests from the `bookstore` directory:

   ```sh
   mvn -f orders/pom.xml -Plive-tests verify
   ```

   The dashboard should show **2 passed** under Integration tests.

2. Press **Ctrl+C** in the Payment terminal. Rerun the same command. The catalog/cart check passes. The checkout receives HTTP `503`, and the dashboard shows the assertion failure and **1 passed, 1 failed**.

3. Restart Payment in its terminal:

   ```sh
   java -jar payment/target/payment-1.0.0.jar
   ```

   Rerun `mvn -f orders/pom.xml -Plive-tests verify` to return to **2 passed**.

Failsafe writes results under `orders/target/failsafe-reports/`. Reaching `package` alone does not run the integration tests. The dashboard shows whichever reports are still on disk, so an earlier integration result remains visible until Maven replaces or cleans it.
