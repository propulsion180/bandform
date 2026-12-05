import { CombinedGraphQLErrors, ServerError } from "@apollo/client/errors";

const GENERIC = "Something went wrong. Please try again.";
const OFFLINE = "Couldn't reach the server. Check your connection and try again.";
const FORBIDDEN = "You don't have permission to do that.";

/**
 * Turns a failed mutation or query into text that's safe to show the user.
 * The backend sends readable messages only for BAD_REQUEST (validation, see
 * GraphQlExceptionResolver); every other server error is generic on purpose,
 * so it is replaced with friendly text instead of being shown raw.
 */
export function friendlyError(error: unknown, fallback: string = GENERIC): string {
  if (CombinedGraphQLErrors.is(error)) {
    const first = error.errors[0];
    const classification = first?.extensions?.classification;
    if (classification === "BAD_REQUEST" && first?.message) return first.message;
    if (classification === "FORBIDDEN" || classification === "UNAUTHORIZED") return FORBIDDEN;
    return fallback;
  }
  // fetch() rejects with a TypeError when the server can't be reached at all.
  if (ServerError.is(error) || error instanceof TypeError) return OFFLINE;
  return fallback;
}
