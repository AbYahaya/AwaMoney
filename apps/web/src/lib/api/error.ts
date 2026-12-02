// Helper extracting user-friendly messages from RFC 9457 ProblemDetail API responses.
export interface ProblemDetailPayload {
  title?: string;
  detail?: string;
  code?: string;
  errors?: Array<{ field?: string; message?: string }>;
}

export function extractApiErrorMessage(error: unknown, fallback: string): string {
  if (!error || typeof error !== "object") {
    return fallback;
  }
  const problem = error as ProblemDetailPayload;
  if (Array.isArray(problem.errors) && problem.errors.length > 0) {
    const first = problem.errors[0];
    if (first?.field && first?.message) {
      return `${first.field}: ${first.message}`;
    }
  }
  if (typeof problem.detail === "string" && problem.detail.trim().length > 0) {
    return problem.detail;
  }
  if (typeof problem.title === "string" && problem.title.trim().length > 0) {
    return problem.title;
  }
  return fallback;
}
