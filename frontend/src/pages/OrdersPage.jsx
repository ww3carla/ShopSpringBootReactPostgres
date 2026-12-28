import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import api from '../api/axios';
import { getErrorMessage } from '../api/errors';

export default function OrdersPage() {
  const { data: orders, isLoading, error } = useQuery({
    queryKey: ['orders'],
    queryFn: () => api.get('/orders').then(res => res.data),
  });

  if (isLoading) return <p className="text-center py-20 text-gray-500">Se încarcă comenzile...</p>;

  if (error) {
    return (
      <p className="text-center py-20 text-red-500">
        {getErrorMessage(error, 'Eroare la încărcarea comenzilor.')}
      </p>
    );
  }

  if (orders.length === 0) {
    return (
      <div className="text-center py-20">
        <h1 className="text-2xl font-bold text-gray-700 mb-4">Nu ai nicio comandă încă</h1>
        <Link to="/" className="text-indigo-600 hover:text-indigo-800 font-medium">Vezi produsele</Link>
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Comenzile mele</h1>

      {orders.map(order => (
        <section key={order.id} className="bg-white shadow rounded-lg overflow-hidden">
          <div className="px-4 py-4 sm:px-6 border-b border-gray-200 flex justify-between items-center gap-4">
            <div>
              <h2 className="font-semibold text-gray-900">Comanda #{order.id}</h2>
              <p className="text-sm text-gray-500">{new Date(order.createdAt).toLocaleString('ro-RO')}</p>
            </div>
            <span className="font-bold text-indigo-600">{order.totalPrice.toFixed(2)} RON</span>
          </div>

          <ul className="divide-y divide-gray-200">
            {order.items.map(item => (
              <li key={item.productId} className="px-4 py-3 sm:px-6 flex justify-between gap-4 text-sm">
                <span className="text-gray-900">{item.productName}</span>
                <span className="text-gray-500 whitespace-nowrap">
                  {item.quantity} x {item.price.toFixed(2)} RON
                </span>
              </li>
            ))}
          </ul>
        </section>
      ))}
    </div>
  );
}
