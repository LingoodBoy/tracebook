import axios, { AxiosError } from "axios";
import type { Result } from "../types/result";
import { message } from "antd";
import { getToken } from "./token";
import { useUserStore } from "@/iam/store/user";

const request = axios.create({
  baseURL: "/api",
});

const whiteList = ["/iam/login", "/iam/register"];

request.interceptors.request.use((config) => {
  if (whiteList.includes(config.url ?? "")) {
    return config;
  }
  const token = getToken();
  if (token) {
    config.headers.set("Authorization", `Bearer ${token}`);
  }
  return config;
});

request.interceptors.response.use(
  (response) => response,
  (error: AxiosError<Result<null>>) => {
    const sentAuth = error.config?.headers.get("Authorization");
    if (error.response?.status == 401 && sentAuth) {
      const token = getToken();
      if (!token || sentAuth !== `Bearer ${token}`) {
        return Promise.reject(error);
      }
      useUserStore.getState().logout();
      error.message = "登录失效，请重新登录";
    } else {
      error.message = error.response?.data?.message ?? error.message;
    }
    message.error(error.message);
    return Promise.reject(error);
  },
);

export async function post<T>(url: string, body?: unknown): Promise<T> {
  const res = await request.post<Result<T>>(url, body);
  return res.data.data;
}

export async function get<T>(url: string, params?: object): Promise<T> {
  const res = await request.get<Result<T>>(url, { params });
  return res.data.data;
}

export async function patch<T>(url: string, body: unknown): Promise<T> {
  const res = await request.patch<Result<T>>(url, body);
  return res.data.data;
}

export async function put<T>(url: string, body: unknown): Promise<T> {
  const res = await request.put<Result<T>>(url, body);
  return res.data.data;
}

export async function del<T = null>(url: string, params?: object): Promise<T> {
  const res = await request.delete<Result<T>>(url, { params });
  return res.data.data;
}
