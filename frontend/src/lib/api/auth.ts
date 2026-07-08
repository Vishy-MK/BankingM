import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export type Role = "CUSTOMER" | "EMPLOYEE" | "MANAGER" | "AUDITOR" | "ADMIN";

export interface TokenPair {
  accessToken: string;
  refreshToken: string;
}

export function register(input: { email: string; password: string; role: Role }): Promise<void> {
  return apiFetch(serviceUrls.auth, "/api/v1/auth/register", { method: "POST", body: input });
}

export function login(input: { email: string; password: string }): Promise<TokenPair> {
  return apiFetch(serviceUrls.auth, "/api/v1/auth/login", { method: "POST", body: input });
}

export function refresh(refreshToken: string): Promise<TokenPair> {
  return apiFetch(serviceUrls.auth, "/api/v1/auth/refresh", { method: "POST", body: { refreshToken } });
}
