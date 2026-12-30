import test from 'node:test';
import assert from 'node:assert/strict';
import { addItem, emptyCart, loadCart, priceCart, quantityOf, removeItem, setItemQuantity } from './cart.js';

const mouse = { id: 2, name: 'Mouse', price: 0.1, stock: 5 };

test('adding the same product increases its quantity and does not save the price', () => {
  const cart = addItem(addItem(emptyCart(), mouse), mouse);
  assert.deepEqual(cart.items, [{ id: 2, name: 'Mouse', quantity: 2 }]);
  assert.equal(quantityOf(cart, 2), 2);
});

test('the total uses the current price', () => {
  const cart = setItemQuantity(addItem(emptyCart(), mouse), 2, 3);
  assert.equal(priceCart(cart, [mouse]).total, '0.30');
  assert.equal(priceCart(cart, [{ ...mouse, price: 20.5 }]).total, '61.50');
});

test('missing, sold out or insufficient products block the order', () => {
  const cart = setItemQuantity(addItem(emptyCart(), mouse), 2, 3);
  assert.equal(priceCart(cart, [mouse]).canOrder, true);
  assert.equal(priceCart(cart, []).canOrder, false);
  assert.equal(priceCart(cart, [{ ...mouse, stock: 0 }]).canOrder, false);
  assert.equal(priceCart(cart, [{ ...mouse, stock: 2 }]).canOrder, false);
  assert.equal(priceCart(emptyCart(), [mouse]).canOrder, false);
});

test('a reload keeps the request id, any change replaces it', () => {
  const cart = addItem(emptyCart(), mouse);
  assert.deepEqual(loadCart(JSON.stringify(cart)), cart);
  assert.notEqual(setItemQuantity(cart, 2, 2).requestId, cart.requestId);
  assert.notEqual(removeItem(cart, 2).requestId, cart.requestId);
});

test('old and broken saved carts are handled', () => {
  const old = loadCart(JSON.stringify([{ ...mouse, quantity: 2 }]));
  assert.deepEqual(old.items, [{ id: 2, name: 'Mouse', quantity: 2 }]);
  assert.ok(old.requestId);
  for (const saved of [null, '{oops', '5', '{}']) assert.deepEqual(loadCart(saved).items, []);
});
