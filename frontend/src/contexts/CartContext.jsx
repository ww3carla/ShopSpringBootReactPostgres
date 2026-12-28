import React, { createContext, useContext, useState, useEffect } from 'react';
import { addItem, emptyCart, loadCart, quantityOf, removeItem, setItemQuantity } from '../utils/cart';

const CartContext = createContext({});

export const useCart = () => useContext(CartContext);

export const CartProvider = ({ children }) => {
  // Coșul ține doar id, nume și cantitate. Prețul și stocul vin mereu din API.
  const [cart, setCart] = useState(() => loadCart(localStorage.getItem('cart')));

  useEffect(() => {
    localStorage.setItem('cart', JSON.stringify(cart));
  }, [cart]);

  const addToCart = (product) => {
    if (quantityOf(cart, product.id) >= product.stock) {
      alert(`Ai deja în coș tot stocul disponibil pentru ${product.name}.`);
      return;
    }
    setCart(prev => addItem(prev, product));
    alert(`${product.name} a fost adăugat în coș!`); // Feedback vizual simplu
  };

  const removeFromCart = (productId) => setCart(prev => removeItem(prev, productId));
  const setQuantity = (productId, quantity) => setCart(prev => setItemQuantity(prev, productId, quantity));
  const clearCart = () => setCart(emptyCart());

  // Calculăm totalul produselor pentru iconița din meniu
  const cartCount = cart.items.reduce((acc, item) => acc + item.quantity, 0);

  return (
    <CartContext.Provider value={{ cart, addToCart, removeFromCart, setQuantity, clearCart, cartCount }}>
      {children}
    </CartContext.Provider>
  );
};
