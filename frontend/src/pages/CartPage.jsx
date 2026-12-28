import React, { useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useCart } from '../contexts/CartContext';
import QuantityInput from '../components/QuantityInput';
import api from '../api/axios';
import { getErrorMessage } from '../api/errors';
import { priceCart } from '../utils/cart';

export default function CartPage() {
  const { cart, removeFromCart, setQuantity, clearCart } = useCart();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  // Ref-ul blochează al doilea click imediat; state-ul doar dezactivează butonul la următoarea randare
  const sending = useRef(false);
  const [isSending, setIsSending] = useState(false);

  // Prețul și stocul actuale, cerute din nou la fiecare deschidere a coșului
  const { data: products, isLoading, error } = useQuery({
    queryKey: ['products'],
    queryFn: () => api.get('/products').then(res => res.data),
  });

  if (cart.items.length === 0) {
    return (
      <div className="text-center py-20">
        <h2 className="text-2xl font-bold text-gray-700 mb-4">Coșul tău este gol</h2>
        <Link to="/" className="text-indigo-600 hover:text-indigo-800 font-medium">
          ← Înapoi la cumpărături
        </Link>
      </div>
    );
  }

  if (isLoading) return <p className="text-center py-20 text-gray-500">Se încarcă coșul...</p>;

  if (error) {
    return (
      <p className="text-center py-20 text-red-500">
        {getErrorMessage(error, 'Eroare la încărcarea prețurilor. Coșul tău este păstrat.')}
      </p>
    );
  }

  const { lines, total, canOrder } = priceCart(cart, products);

  const handleCheckout = async () => {
    if (sending.current) return;
    if (!confirm(`Confirmi comanda în valoare de ${total} RON?`)) return;

    sending.current = true;
    setIsSending(true);
    try {
      await api.post('/orders', {
        items: cart.items.map(item => ({ productId: item.id, quantity: item.quantity })),
        requestId: cart.requestId,
        expectedTotal: total,
      });
      clearCart();
      queryClient.invalidateQueries({ queryKey: ['orders'] });
      alert('Comanda a fost plasată cu succes!');
      navigate('/orders');
    } catch (err) {
      alert(err.response
        ? getErrorMessage(err, 'Eroare la plasarea comenzii.')
        : 'Nu am primit răspuns de la server. Poți încerca din nou: comanda nu se va dubla.');
    } finally {
      // Și după o eroare: prețul sau stocul s-au schimbat probabil
      queryClient.invalidateQueries({ queryKey: ['products'] });
      sending.current = false;
      setIsSending(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto bg-white shadow overflow-hidden sm:rounded-lg mt-10">
      <div className="px-4 py-5 sm:px-6 border-b border-gray-200">
        <h1 className="text-2xl font-bold text-gray-900">Coș de Cumpărături</h1>
      </div>

      <ul className="divide-y divide-gray-200">
        {lines.map(({ id, name, quantity, product, problem, cents }) => (
          <li key={id} className="p-4 flex flex-wrap items-center justify-between gap-4 hover:bg-gray-50">
            <div className="flex items-center space-x-4">
              <img
                src={product?.imageUrl || `https://placehold.co/100?text=${encodeURIComponent(product?.name ?? name)}`}
                alt=""
                className="w-16 h-16 object-cover rounded border"
              />
              <div>
                <p className="text-lg font-medium text-gray-900">{product?.name ?? name}</p>
                {product && <p className="text-sm text-gray-500">{product.price.toFixed(2)} RON / buc.</p>}
                {problem && <p className="text-sm font-medium text-red-600">{problem}</p>}
              </div>
            </div>

            <div className="flex items-center gap-6">
              {product && product.stock > 0 && (
                <QuantityInput
                  value={quantity} max={product.stock} label={product.name} disabled={isSending}
                  onChange={q => setQuantity(id, q)}
                />
              )}
              <span className="font-bold text-indigo-600 whitespace-nowrap">{(cents / 100).toFixed(2)} RON</span>
              <button
                onClick={() => removeFromCart(id)}
                disabled={isSending}
                className="text-red-500 hover:text-red-700 text-sm font-semibold"
              >
                Șterge
              </button>
            </div>
          </li>
        ))}
      </ul>

      <div className="bg-gray-50 px-4 py-5 sm:px-6 border-t border-gray-200 flex justify-between items-center">
        <div className="text-xl font-bold text-gray-900">
          Total: <span className="text-indigo-600">{total} RON</span>
        </div>

        <button
          onClick={handleCheckout}
          disabled={!canOrder || isSending}
          className="bg-green-600 hover:bg-green-700 disabled:bg-gray-400 disabled:cursor-not-allowed text-white px-6 py-3 rounded-md font-medium shadow-md transition-colors"
        >
          {isSending ? 'Se trimite...' : 'Finalizează Comanda'}
        </button>
      </div>
    </div>
  );
}
