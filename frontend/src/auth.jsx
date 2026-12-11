import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { ApiError, api } from './api';

const KEY = 'marquee.session';
const AuthContext = createContext(null);

function readSession() {
  try {
    const raw = localStorage.getItem(KEY);
    if (!raw) return null;
    const session = JSON.parse(raw);
    if (!session?.token || !session?.user || !session?.expiresAt || Date.now() >= session.expiresAt) {
      localStorage.removeItem(KEY);
      return null;
    }
    return session;
  } catch {
    localStorage.removeItem(KEY);
    return null;
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(readSession);

  const login = useCallback((auth) => {
    const next = {
      token: auth.accessToken,
      user: auth.user,
      expiresAt: Date.now() + Number(auth.expiresInMs || 0),
    };
    localStorage.setItem(KEY, JSON.stringify(next));
    setSession(next);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(KEY);
    setSession(null);
  }, []);

  const value = useMemo(() => ({
    user: session?.user ?? null,
    token: session?.token ?? null,
    login,
    logout,
  }), [session, login, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}

export function useAuthedApi() {
  const { token, logout } = useAuth();
  return useCallback(async (path, options = {}) => {
    try {
      return await api(path, { ...options, token });
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) logout();
      throw error;
    }
  }, [token, logout]);
}
