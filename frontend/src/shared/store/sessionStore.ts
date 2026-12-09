import { create } from 'zustand';
import { persist } from 'zustand/middleware';

import { clearAuthToken, setAuthToken } from '@/api/http';

export interface SessionUser {
  id: string;
  nickname: string;
  email: string;
}

interface SessionState {
  user: SessionUser | null;
  token: string | null;
  setSession: (user: SessionUser, token: string) => void;
  logout: () => void;
}

/**
 * 会话状态（US-02）：登录成功后保存用户与令牌，刷新页面从 localStorage 恢复。
 *
 * <p>令牌同时写入 `co.token`，供 axios 拦截器统一加 `Authorization` 头。</p>
 */
export const useSessionStore = create<SessionState>()(
  persist(
    (set) => ({
      user: null,
      token: null,
      setSession: (user, token) => {
        setAuthToken(token);
        set({ user, token });
      },
      logout: () => {
        clearAuthToken();
        set({ user: null, token: null });
      },
    }),
    {
      name: 'campus-overflow-session',
      partialize: (state) => ({ user: state.user, token: state.token }),
    },
  ),
);
