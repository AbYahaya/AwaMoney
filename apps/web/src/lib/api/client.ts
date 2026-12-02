// Typed openapi-fetch REST client configured with base URL and cookie credentials.
import createClient from "openapi-fetch";
import type { paths } from "@/lib/api/schema";
import { env } from "@/lib/config/env";

/**
 * Typed REST client generated from the Spring Boot OpenAPI specification.
 */
export const apiClient = createClient<paths>({
  baseUrl: env.apiBaseUrl,
  credentials: "include",
});
