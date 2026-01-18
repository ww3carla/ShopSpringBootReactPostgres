import React, { useState } from 'react';
import { useAuth } from '../contexts/AuthContext';
import { useNavigate } from 'react-router-dom';
import api from '../api/axios';
import { log } from 'firebase/firestore/pipelines';

export default function RegisterPage() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const { login } = useAuth();
  const navigate = useNavigate();

    const handleSubmit = async (e) => {
        e.preventDefault();

        try {
            const { data } = await api.post('/auth/register', { username, password });

            const userData = {
                role: data.role,
                username: data.username || username,
                id: data.id || username
            };

            login(data.token, userData);
            navigate('/');
        } catch (err) {
            const status = err.response?.status;

            if (status === 409 || status === 400) {
                const msg = 
                    err.response?.data?.message ||
                    err.response?.data?.error ||
                    'Email already exists';
                alert(msg);
            } else {
                alert('Nu s-a putut înregistra utilizatorul. Incearca din nou.');
            }
        }
    };

    return (
    <div className="min-h-screen flex items-center justify-center bg-gray-100">
      <form onSubmit={handleSubmit} className="bg-white p-8 rounded shadow-md w-96">
        <h2 className="text-2xl font-bold mb-6 text-center">Register</h2>

        <input
          className="w-full mb-4 px-3 py-2 border rounded"
          placeholder="Username"
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          required
        />

        <input
          className="w-full mb-6 px-3 py-2 border rounded"
          type="password"
          placeholder="Password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />

        <button type="submit" className="w-full bg-blue-600 text-white py-2 rounded hover:bg-blue-700">
          Create account
        </button>

        <p className="text-sm text-center mt-4">
          Ai deja cont? <a className="text-blue-600 underline" href="/login">Login</a>
        </p>
      </form>
    </div>
  );
}