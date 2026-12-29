import { create } from "zustand";
import type { UserResponse } from "../types/user";
import { devtools } from "zustand/middleware";
import { getToken, removeToken, setToken } from "@/common/utils/token";
import { me } from "../api/user";

interface UserStore {
  user?: UserResponse | null;
  setUser(user: UserResponse | null): void;
  setAccessToken(token: string, remember: boolean): void;
  initAuth(): Promise<void>;
  logout(): void;
}

const devtoolsConfig = {
  name: "UserStore",
  enabled: import.meta.env.DEV,
};

const initUserStore = devtools<UserStore>((set, get) => {
  return {
    user: undefined,

    setUser(user) {
      set({ user });
    },

    setAccessToken(token, remember) {
      setToken(token, remember);
    },

    async initAuth() {
      const token = getToken();
      if (!token) {
        get().setUser(null);
        return;
      }
      try {
        const userResponse = await me();
        if (getToken() === token) {
          get().setUser(userResponse);
        }
      } catch (error) {
        if (getToken() === token) {
          throw error;
        }
      }
    },

    logout() {
      removeToken();
      get().setUser(null);
    },
  };
}, devtoolsConfig);

export const useUserStore = create(initUserStore);
