import React, { createContext, useContext, useEffect, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('vo_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [authModalOpen, setAuthModalOpen] = useState(false);

  useEffect(() => {
    const token = localStorage.getItem('vo_access_token');
    if (token) {
      api
        .get('/auth/me')
        .then(({ data }) => {
          setUser(data);
          localStorage.setItem('vo_user', JSON.stringify(data));
        })
        .catch(() => {
          // Handled silently on boot if token expired
        });
    }

    const onExpired = () => {
      setUser(null);
    };
    window.addEventListener('vo:session-expired', onExpired);
    return () => window.removeEventListener('vo:session-expired', onExpired);
  }, []);

  const persistSession = (authData) => {
    localStorage.setItem('vo_access_token', authData.accessToken);
    localStorage.setItem('vo_refresh_token', authData.refreshToken);
    localStorage.setItem('vo_user', JSON.stringify(authData.user));
    setUser(authData.user);
    setAuthModalOpen(false);
  };

  const login = async (email, password) => {
    const { data } = await api.post('/auth/login', { email, password });
    persistSession(data);
    return data.user;
  };

  const register = async (fullName, email, password) => {
    const { data } = await api.post('/auth/register', { fullName, email, password });
    persistSession(data);
    return data.user;
  };

  const logout = () => {
    localStorage.removeItem('vo_access_token');
    localStorage.removeItem('vo_refresh_token');
    localStorage.removeItem('vo_user');
    setUser(null);
  };

  const refreshProfile = async () => {
    if (!localStorage.getItem('vo_access_token')) return;
    const { data } = await api.get('/auth/me');
    setUser(data);
    localStorage.setItem('vo_user', JSON.stringify(data));
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        isAdmin: user?.role === 'ADMIN',
        authModalOpen,
        setAuthModalOpen,
        login,
        register,
        logout,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
