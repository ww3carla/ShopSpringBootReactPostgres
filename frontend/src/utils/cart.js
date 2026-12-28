// Pure cart logic, without React, so it can be tested with "npm test".

const newCart = (items = []) => ({ items, requestId: crypto.randomUUID() });

// requestId identifies this exact cart: any change gets a new one, a retry keeps it.
export const emptyCart = () => newCart();

export function loadCart(saved) {
  try {
    const data = JSON.parse(saved);
    // Older versions saved a plain array with the whole product, including its price
    const items = Array.isArray(data) ? data : data?.items;
    if (!Array.isArray(items)) return emptyCart();
    const clean = items
      .filter(i => i?.id != null && Number.isInteger(i.quantity) && i.quantity > 0)
      .map(({ id, name, quantity }) => ({ id, name, quantity }));
    return data.requestId ? { items: clean, requestId: data.requestId } : newCart(clean);
  } catch {
    return emptyCart();
  }
}

export function addItem(cart, product) {
  const exists = cart.items.some(i => i.id === product.id);
  return newCart(exists
    ? cart.items.map(i => (i.id === product.id ? { ...i, quantity: i.quantity + 1 } : i))
    : [...cart.items, { id: product.id, name: product.name, quantity: 1 }]);
}

export const removeItem = (cart, id) => newCart(cart.items.filter(i => i.id !== id));

export const setItemQuantity = (cart, id, quantity) =>
  newCart(cart.items.map(i => (i.id === id ? { ...i, quantity } : i)));

export const quantityOf = (cart, id) => cart.items.find(i => i.id === id)?.quantity ?? 0;

// Joins the saved quantities with the current products. Sums are in bani (integers),
// because 0.1 + 0.2 is not exactly 0.3 in JavaScript.
export function priceCart(cart, products) {
  const lines = cart.items.map(item => {
    const product = products.find(p => p.id === item.id);
    let problem = null;
    if (!product) problem = 'Produsul nu mai este disponibil.';
    else if (product.stock === 0) problem = 'Stoc epuizat.';
    else if (item.quantity > product.stock) problem = `Mai sunt doar ${product.stock} bucăți.`;
    const cents = product ? Math.round(product.price * 100) * item.quantity : 0;
    return { ...item, product, problem, cents };
  });
  return {
    lines,
    total: (lines.reduce((sum, l) => sum + l.cents, 0) / 100).toFixed(2),
    canOrder: lines.length > 0 && lines.every(l => !l.problem),
  };
}
