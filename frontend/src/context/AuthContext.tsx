import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, userApi } from '../api/endpoints';
import { registerUnauthorizedHandler, tokenStorage } from '../api/client';
import type { UserDto } from '../types/api';

interface AuthContextValue {
  user: UserDto | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<UserDto>;
  register: (name: string, email: string, password: string) => Promise<UserDto>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  setUser: React.Dispatch<React.SetStateAction<UserDto | null>>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserDto | null>(() => tokenStorage.getStoredUser());
  const [isLoading, setIsLoading] = useState<boolean>(() => Boolean(tokenStorage.getAccessToken()));

  const handleForcedLogout = useCallback(() => {
    tokenStorage.clear();
    setUser(null);
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(handleForcedLogout);
  }, [handleForcedLogout]);

  const refreshUser = useCallback(async () => {
    if (!tokenStorage.getAccessToken()) {
      setIsLoading(false);
      return;
    }
    try {
      const profile = await userApi.getProfile();
      tokenStorage.updateStoredUser(profile);
      setUser(profile);
    } catch {
      tokenStorage.clear();
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const login = async (email: string, password: string) => {
    const auth = await authApi.login({ email, password });
    tokenStorage.setSession(auth);
    setUser(auth.user);
    return auth.user;
  };

  const register = async (name: string, email: string, password: string) => {
    const auth = await authApi.register({ name, email, password });
    tokenStorage.setSession(auth);
    setUser(auth.user);
    return auth.user;
  };

  const logout = async () => {
    const refreshToken = tokenStorage.getRefreshToken();
    try {
      await authApi.logout(refreshToken);
    } finally {
      tokenStorage.clear();
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: Boolean(user),
        isLoading,
        login,
        register,
        logout,
        refreshUser,
        setUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
