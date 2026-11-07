import { createContext, useContext, useEffect, useState } from 'react';
import client from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('dtp_token');
    if (!token) {
      setLoading(false);
      return;
    }
    client.get('/me')
      .then((res) => setUser(res.data))
      .catch(() => {
        localStorage.removeItem('dtp_token');
      })
      .finally(() => setLoading(false));
  }, []);

  function login(token, userDto) {
    localStorage.setItem('dtp_token', token);
    setUser(userDto);
  }

  function logout() {
    localStorage.removeItem('dtp_token');
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
