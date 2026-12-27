import { makeHandler } from "./handler.mjs";

// The deploy tool pins this literal in the upload only. The checkout defaults to test.
const environment = "test";
const keys = JSON.parse(Deno.env.get("SUPABASE_PUBLISHABLE_KEYS") ?? "{}");
Deno.serve(makeHandler(
  Deno.env.get("SUPABASE_URL"),
  keys.default ?? Deno.env.get("CALMA_PUBLISHABLE_KEY"),
  fetch,
  environment,
));
