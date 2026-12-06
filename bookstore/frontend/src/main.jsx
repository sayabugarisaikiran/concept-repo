import React, { useEffect, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import { cartSnapshot, cover, money, readReceipts, request, saveReceipts } from "./store";
import "./styles.css";

const views = ["catalog", "cart", "payments", "orders"];

function currentView() {
  const hash = location.hash.slice(1);
  return views.includes(hash) || hash === "payment-success" ? hash : "catalog";
}

function Navigation({ view, count }) {
  return <header className="top">
    <div className="bar">
      <a className="brand" href="#catalog"><span aria-hidden="true">CB</span> Campus Bookstore</a>
      <nav aria-label="Bookstore">
        {views.map((name) => <a key={name} href={"#" + name} aria-current={name === view ? "page" : undefined}>
          {name}{name === "cart" && <span id="cart-count" className="count">{count}</span>}
        </a>)}
      </nav>
    </div>
  </header>;
}

function Catalog({ books, count, busy, onAdd }) {
  return <>
    <section className="hero">
      <div>
        <h1>Books for<br />better builds.</h1>
        <p>Browse the DevOps shelf, from team culture to real-world delivery.</p>
        <a className="button light" href="#cart">View cart{count > 0 ? " · " + count : ""}</a>
      </div>
      {books.length > 0 && <div className="hero-covers" aria-hidden="true">
        {books.slice(0, 3).map((book) => <img key={book.id} src={cover(book.id)} alt="" />)}
      </div>}
    </section>
    <section aria-labelledby="shelf-heading">
      <div className="shelf-heading"><h2 id="shelf-heading">The DevOps shelf</h2><span>{books.length} titles</span></div>
      <div id="book-catalog" className="catalog">
        {books.map((book) => <article className="book" key={book.id}>
          <div className="book-art"><img src={cover(book.id)} alt="" /></div>
          <div className="book-copy">
            <h3>{book.title}</h3><p className="muted">{book.author}</p>
            <div className="book-actions"><strong>{money(book.priceCents)}</strong>
              <button data-id={book.id} disabled={busy} onClick={() => onAdd(book)}>Add to cart</button>
            </div>
          </div>
        </article>)}
      </div>
    </section>
  </>;
}

function Cart({ items, busy, checkingOut, changeQuantity, checkout }) {
  const total = items.reduce((sum, item) => sum + item.priceCents * item.quantity, 0);
  return <section className="detail">
    <h1>Shopping cart</h1>
    {items.length === 0 ? <div className="panel empty">
      <p>Your cart is empty.</p><a href="#catalog">Browse the catalog</a>
    </div> : <div className="panel">
      <div className="row-heading"><span>Book</span><span>Price</span></div>
      <div id="cart-items">{items.map((item) => <article className="cart-line" key={item.id}>
        <img src={cover(item.id)} alt="" />
        <div><h2>{item.title}</h2><p className="muted">{item.author}</p>
          <div className="line-actions">
            <div className="quantity" aria-label={"Quantity for " + item.title}>
              <button aria-label={"Decrease quantity of " + item.title} disabled={busy} onClick={() => changeQuantity("PATCH", item.id)}>−</button>
              <span>{item.quantity}</span>
              <button aria-label={"Increase quantity of " + item.title} disabled={busy || item.quantity >= 99} onClick={() => changeQuantity("POST", item.id)}>+</button>
            </div>
            <button className="text-button" aria-label={"Remove " + item.title} disabled={busy} onClick={() => changeQuantity("DELETE", item.id)}>Remove</button>
          </div>
        </div>
        <div className="line-price"><strong>{money(item.priceCents * item.quantity)}</strong>
          {item.quantity > 1 && <span className="muted">{money(item.priceCents)} each</span>}
        </div>
      </article>)}</div>
      <div className="cart-footer"><strong>Subtotal {money(total)}</strong>
        <button id="order" disabled={busy} onClick={checkout}>{checkingOut ? "Processing payment…" : "Proceed to payment"}</button>
      </div>
    </div>}
  </section>;
}

function ReceiptPage({ receipts, invoices }) {
  return <section className="detail">
    <h1>{invoices ? "Payments" : "Orders"}</h1>
    {receipts.length === 0 && <div className="panel empty">
      <p>{invoices ? "No invoices yet." : "No orders yet."}</p><a href="#catalog">Browse the catalog</a>
    </div>}
    <div id={invoices ? "invoice-results" : "order-results"} className="receipts">
      {receipts.map((receipt) => <article className="panel receipt" key={receipt.orderNumber + receipt.placedAt}>
        <div className="receipt-head">
          <div><h2>{invoices ? "Invoice" : "Order"}</h2><span className="muted reference">#{receipt.orderNumber}</span></div>
          <time dateTime={receipt.placedAt} className="muted">
            {new Date(receipt.placedAt).toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" })}
          </time>
        </div>
        {receipt.items.map((item) => <div className="receipt-item" key={item.bookId}>
          {!invoices && <img src={cover(item.bookId)} alt="" />}
          <div><h3>{item.title}</h3><span className="muted">Quantity {item.quantity}</span></div>
          <strong>{money(item.unitCents * item.quantity)}</strong>
        </div>)}
        <div className="receipt-total">Total {money(receipt.totalCents)}</div>
        {invoices && <p className="muted">No funds were transferred.</p>}
      </article>)}
    </div>
  </section>;
}

function App() {
  const [view, setView] = useState(currentView);
  const [books, setBooks] = useState([]);
  const [cart, setCart] = useState({});
  const [receipts, setReceipts] = useState(readReceipts);
  const [loading, setLoading] = useState(true);
  const [action, setAction] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const successHeading = useRef(null);

  useEffect(() => {
    const sync = () => { setView(currentView()); setMessage(""); setError(""); };
    window.addEventListener("hashchange", sync);
    return () => window.removeEventListener("hashchange", sync);
  }, []);

  useEffect(() => {
    Promise.allSettled([request("/products").then((response) => response.json()), cartSnapshot()])
      .then(([catalog, contents]) => {
        if (catalog.status === "fulfilled") setBooks(catalog.value);
        else setError("The catalog is unavailable. Check that Products is running on port 8080.");
        if (contents.status === "fulfilled") setCart(contents.value);
        else if (catalog.status === "fulfilled") setError(contents.reason.message);
      })
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (view !== "payment-success") return;
    successHeading.current?.focus();
    const timer = setTimeout(() => {
      if (currentView() === "payment-success") location.replace("#orders");
    }, receipts.length ? 4000 : 0);
    return () => clearTimeout(timer);
  }, [view, receipts.length]);

  async function updateCart(method, id, title) {
    setAction("cart");
    setError("");
    setMessage("");
    try {
      setCart(await cartSnapshot(method, id));
      if (title) setMessage(title + " added to cart.");
    } catch (failure) {
      setError(failure.message);
    } finally {
      setAction("");
    }
  }

  async function checkout() {
    setAction("checkout");
    setError("");
    try {
      const receipt = await (await request("/orders", "POST")).json();
      receipt.items = receipt.items.map((item) => ({
        ...item,
        title: books.find((book) => book.id === item.bookId)?.title ?? item.bookId,
      }));
      const updated = [receipt, ...receipts];
      setReceipts(updated);
      saveReceipts(updated);
      setCart({});
      if (currentView() === "cart") location.hash = "payment-success";
    } catch (failure) {
      setError(failure.message);
    } finally {
      setAction("");
    }
  }

  const items = books.filter(({ id }) => cart[id]).map((book) => ({ ...book, quantity: cart[book.id] }));
  const count = items.reduce((sum, item) => sum + item.quantity, 0);
  const busy = loading || Boolean(action);
  const latest = receipts[0];

  return <>
    <Navigation view={view} count={count} />
    <main data-view={view}>
      {error && <p className="feedback error" role="alert">{error}</p>}
      {message && <p className="feedback" role="status">{message}</p>}
      {loading && <p className="feedback" role="status">Loading bookstore…</p>}
      {view === "catalog" && <Catalog books={books} count={count} busy={busy}
        onAdd={(book) => updateCart("POST", book.id, book.title)} />}
      {view === "cart" && !loading && <Cart items={items} busy={busy} checkingOut={action === "checkout"}
        changeQuantity={updateCart} checkout={checkout} />}
      {view === "orders" && <ReceiptPage receipts={receipts} />}
      {view === "payments" && <ReceiptPage receipts={receipts} invoices />}
      {view === "payment-success" && latest && <section className="detail">
        <div className="panel success">
          <span className="success-icon" aria-hidden="true">✓</span>
          <h1 ref={successHeading} tabIndex={-1}>Payment successful</h1>
          <p className="reference">Order #{latest.orderNumber} · {money(latest.totalCents)}</p>
          <p>Opening your orders in a few seconds.</p>
          <a href="#orders" className="button" onClick={(event) => { event.preventDefault(); location.replace("#orders"); }}>View orders now</a>
          <p className="muted">No funds were transferred.</p>
        </div>
      </section>}
    </main>
  </>;
}

createRoot(document.getElementById("root")).render(<App />);
