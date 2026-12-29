export interface RegisterRequest {
  account: string;
  name: string;
  password: string;
}

export interface LoginRequest {
  account: string;
  password: string;
}

export interface TokenResponse {
  accessToken: string;
  tokenType: string;
  expiresAt: string;
}

export interface UserResponse {
    id: number
    account: string
    name: string
    createdAt: string
    updatedAt: string
    defaultSpaceId: number
}

