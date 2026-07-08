"use client";

import { createContext, useContext, useEffect, useMemo, useState, ReactNode, useCallback } from "react";
import { decodeJwt, isExpired, JwtClaims } from "./jwt";

const STORAGE_KEY = "bankingm.auth";

interface StoredTokens {
  accessToken: string;
  refreshToken: string;
}

interface AuthContextValue {
  accessToken: string | null;
  refreshToken: string | null;
  user: JwtClaims | null;
  isLoading: boolean;
  login: (tokens: StoredTokens) => void;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [tokens, setTokens] = useState<StoredTokens | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    // One-time hydration from localStorage on mount - this is the
    // "subscribe to an external system" case the set-state-in-effect rule
    // itself calls out as fine, not the "derived state" case it warns
    // against. window/localStorage don't exist during SSR, so this can't
    // be a lazy useState initializer instead.
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (raw) {
      try {
        setTokens(JSON.parse(raw) as StoredTokens);
      } catch {
        window.localStorage.removeItem(STORAGE_KEY);
      }
    }
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setIsLoading(false);
  }, []);

  const login = useCallback((newTokens: StoredTokens) => {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(newTokens));
    setTokens(newTokens);
  }, []);

  const logout = useCallback(() => {
    window.localStorage.removeItem(STORAGE_KEY);
    setTokens(null);
  }, []);

  const user = useMemo(() => {
    if (!tokens) return null;
    const claims = decodeJwt(tokens.accessToken);
    if (!claims || isExpired(claims)) return null;
    return claims;
  }, [tokens]);

  const value = useMemo<AuthContextValue>(
    () => ({
      accessToken: tokens?.accessToken ?? null,
      refreshToken: tokens?.refreshToken ?? null,
      user,
      isLoading,
      login,
      logout,
    }),
    [tokens, user, isLoading, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within AuthProvider");
  return ctx;
}
