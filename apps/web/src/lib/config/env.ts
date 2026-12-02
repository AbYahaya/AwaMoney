// Typed frontend environment configuration reading NEXT_PUBLIC_API_BASE_URL.
const DEFAULT_API_BASE_URL = "http://localhost:8080";

export const env = {
  apiBaseUrl: (process.env.NEXT_PUBLIC_API_BASE_URL ?? DEFAULT_API_BASE_URL).replace(/\/+$/, ""),
} as const;
