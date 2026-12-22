import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('bugflow.token')));

  const signOut = useCallback(() => {
    localStorage.removeItem('bugflow.token');
    setUser(null);
  }, []);

  const acceptAuth = useCallback((response) => {
    localStorage.setItem('bugflow.token', response.accessToken);
    setUser(response.user);
  }, []);

  useEffect(() => {
    if (!localStorage.getItem('bugflow.token')) {
      setLoading(false);
      return;
    }
    authApi.me().then(({ data }) => setUser(data))
      .catch((error) => {
        if (error.response?.status === 401) signOut();
      })
      .finally(() => setLoading(false));
  }, [signOut]);

  useEffect(() => {
    const handleUnauthorized = () => signOut();
    window.addEventListener('bugflow:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('bugflow:unauthorized', handleUnauthorized);
  }, [signOut]);

  const value = useMemo(() => ({ user, loading, acceptAuth, signOut, setUser }), [user, loading, acceptAuth, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error('useAuth must be used inside AuthProvider');
  return value;
}
