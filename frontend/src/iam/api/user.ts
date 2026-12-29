import { get, post } from "@/common/utils/request";
import type {
  LoginRequest,
  RegisterRequest,
  TokenResponse,
  UserResponse,
} from "../types/user";

export async function register(registerRequest: RegisterRequest) {
  const tokenResponse = await post<TokenResponse>(
    "/iam/register",
    registerRequest,
  );
  return tokenResponse;
}

export async function login(loginRequest: LoginRequest) {
  const tokenResponse = await post<TokenResponse>("/iam/login", loginRequest);
  return tokenResponse;
}

export async function me() {
  return await get<UserResponse>("/iam/me");
}
