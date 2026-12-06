# React storefront

The React app uses the same Java Products, Cart, Orders, and Payment services. The storefront and the Java backend can be built separately.

## Run in iximiuz Labs

1. Start all four Java services using [the bookstore instructions](../README.md). Products must be available on port 8080.
2. Use Node.js 22.12 or newer. From this directory run:

```sh
npm ci
npm run dev
```

3. Open or forward port 5173. The frontend proxies catalog, cover images, cart, and order requests to Products on the same lab machine.

If your forwarded URL is blocked by Vite's host check, restart with `BOOKSTORE_FRONTEND_HOST` set to the exact hostname of that URL, without a scheme or port.

## Build and inspect

```sh
npm run build
ls dist
npm run preview
```

Preview the built bundle on port 4173 with the Java services running. Compare the assets under `dist/` with the artifacts under the Maven services' `target/` folders. Order and invoice history is stored in the current browser tab and origin, so the React port has its own history.

## Where Python fits

Use Python for a checkout smoke-test command. It can call the demo HTTP endpoints, check the health of the Java services, and verify that a checkout returns the expected book and total. Students can build and install the tool as a wheel and run it against either frontend setup's Java backend. A smoke checkout changes the lab cart, so run it against a disposable lab instance.
