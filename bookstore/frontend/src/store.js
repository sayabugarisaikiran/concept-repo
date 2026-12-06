const receiptKey = "campus-bookstore.receipts";
const currency = new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" });

export const money = (cents) => currency.format(cents / 100);
export const cover = (id) => "/covers/" + id + ".png";

export async function request(path, method = "GET", body) {
  const response = await fetch(path, { method, body });
  if (!response.ok) throw new Error(await response.text() || "The request could not be completed.");
  return response;
}

export async function cartSnapshot(method, id) {
  const body = await (await request("/cart", method, id)).text();
  return Object.fromEntries(body.split("\n").filter(Boolean).map((line) => {
    const [bookId, quantity] = line.split("=");
    return [bookId, Number(quantity)];
  }));
}

export function readReceipts() {
  try {
    return JSON.parse(sessionStorage.getItem(receiptKey) ?? "[]").map((receipt) => ({
      ...receipt,
      items: receipt.items ?? [{
        bookId: receipt.bookId,
        title: receipt.title,
        quantity: receipt.quantity,
        unitCents: receipt.totalCents / receipt.quantity,
      }],
    }));
  } catch {
    return [];
  }
}

export function saveReceipts(receipts) {
  try {
    sessionStorage.setItem(receiptKey, JSON.stringify(receipts));
  } catch {
    // React still displays the receipts in this tab if storage is unavailable.
  }
}
