import { defineConfig } from "vite";

const java = "http://127.0.0.1:8080";
const proxy = {
  "/products": java,
  "/covers": java,
  "/cart": java,
  "/orders": java,
};
const allowedHosts = process.env.BOOKSTORE_FRONTEND_HOST ? [process.env.BOOKSTORE_FRONTEND_HOST] : [];

export default defineConfig({
  server: { port: 5173, strictPort: true, proxy, allowedHosts },
  preview: { port: 4173, strictPort: true, proxy, allowedHosts },
});
