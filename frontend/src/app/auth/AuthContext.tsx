import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { api, clearCredentials, hasCredentials, setCredentials } from '../../shared/api/client';
import type { CurrentUser, Role } from '../../shared/types/api';

interface AuthState {
  user: CurrentUser | null;
  loading: boolean;
  login(username: string, password: string): Promise<CurrentUser>;
  logout(): void;
}

const Ctx = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [loading, setLoading] = useState(hasCredentials());

  useEffect(() => {
    if (!hasCredentials()) return;
    api.get<CurrentUser>('/api/security/me').then(setUser).catch(() => clearCredentials()).finally(() => setLoading(false));
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    setCredentials(username, password);
    try {
      const me = await api.get<CurrentUser>('/api/security/me');
      setUser(me);
      return me;
    } catch (e) {
      clearCredentials();
      throw e;
    }
  }, []);

  const logout = useCallback(() => {
    clearCredentials();
    setUser(null);
  }, []);

  return <Ctx.Provider value={{ user, loading, login, logout }}>{children}</Ctx.Provider>;
}

export function useAuth(): AuthState {
  const c = useContext(Ctx);
  if (!c) throw new Error('AuthProvider missing');
  return c;
}

export function homeFor(role: Role): string {
  return role === 'ADMIN' ? '/admin/skus' : role === 'DESIGNER' ? '/designer/library' : '/consultant/library';
}
